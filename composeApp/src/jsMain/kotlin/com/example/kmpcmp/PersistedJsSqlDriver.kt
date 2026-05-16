package com.example.kmpcmp

// Coroutines 文档见: docs/coroutines-overview.md（包含各平台实现与注意事项）

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.sqljs.Database
import app.cash.sqldelight.driver.sqljs.JsSqlDriver
import app.cash.sqldelight.driver.sqljs.SqlJsStatic
import app.cash.sqldelight.driver.sqljs.initSqlJs
import kotlinx.browser.localStorage
import kotlinx.coroutines.await
import kotlin.js.Promise

/**
 * 对 SQLDelight sqljs-driver 的持久化包装。
 *
 * **文件位置：** `composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt`
 *
 * 为什么需要这个类：
 * sql.js 底层是 Emscripten 编译的 SQLite WASM，它的 db.export() 返回的 Uint8Array
 * 与 WASM 线性内存共享 ArrayBuffer。当 WASM 内存增长时，旧的 ArrayBuffer 会被标记为
 * detached，而 Kotlin/JS 协程框架在恢复/GC 时可能触碰这些失效引用，导致
 * CoroutinesInternalError。因此本实现完全绕过 db.export()，改为将表数据序列化为
 * 简单字符串保存到 localStorage，恢复时重新 INSERT 到新数据库。
 */
// 类说明（来龙去脉）：
// - `internal constructor`：构造函数可见性为 module 内部可见（同一模块可访问，模块外不可见），
//   用于限制该驱动的实例化只能在本模块内完成，防止外部直接 new。
// - `private val db: Database`：主构造函数参数同时声明为类的私有只读属性，保存底层 sql.js `Database` 实例，
//   该属性仅在类内部可见，用于把底层数据库传给委托的 `JsSqlDriver`。
// - `: SqlDriver by JsSqlDriver(db)`：Kotlin 的接口委托（delegation），表示该类实现 `SqlDriver` 接口，
//   但实现逻辑委托给 `JsSqlDriver(db)` 的实例，从而复用 SQLDelight 的 JS 驱动实现，
//   同时允许在本类中添加额外的持久化/恢复逻辑（如 `saveUsers`、`loadUsers`）。
// 例：等价于在类中持有 `private val delegate = JsSqlDriver(db)` 并将 `SqlDriver` 的方法转发给 `delegate`。
// 设计意图：通过委托复用现有驱动，避免重复实现，同时能对行为进行包装或扩展。
// 让构造函数保持 internal，可以强制外部优先走 create(schema) 完成建表后再拿到可用实例。
class PersistedJsSqlDriver internal constructor(
    private val db: Database,
) : SqlDriver by JsSqlDriver(db) {

    /**
     * 将用户列表序列化后保存到浏览器的 localStorage。
     *
     * 序列化格式：name1:age1,name2:age2
     * 对 name 中的特殊字符（反斜杠、逗号、冒号）做简单转义，避免解析歧义。
     *
     * @param users 要保存的用户列表，每个元素为 (name, age) 对
     */
    fun saveUsers(users: List<Pair<String, Long>>) {
        try {
            val serialized = users.joinToString(",") { (name, age) ->
                // 转义顺序很重要：先转义反斜杠，再转义分隔符
                val escaped = name
                    .replace("\\", "\\\\")
                    .replace(",", "\\,")
                    .replace(":", "\\:")
                "$escaped:$age"
            }
            localStorage.setItem(DB_KEY, serialized)
        } catch (e: Throwable) {
            console.error("保存用户数据失败", e)
        }
    }

    /**
     * Kotlin 的 `companion object`（伴生对象）：
     *
     * - 类似 Java 的 `static` 成员容器：伴生对象中的属性和函数属于外部类的单例，
     *   可以通过类名直接访问（在此文件内为 private，仅类内可见）。
     * - 常用于放置工厂方法（如 `create`）、静态常量（如 `DB_KEY`）以及与类紧密相关的工具函数。
     * - 伴生对象可以包含 `suspend` 函数或实现接口；它本身在运行时是一个单例对象。
     *
     * 本处伴生对象包含：
     * - `DB_KEY`：localStorage 的键名（私有常量）
     * - `create(schema)`：一个 `suspend` 工厂方法，用于异步初始化并返回 `PersistedJsSqlDriver`
     * - `loadUsers()`：从 localStorage 解析并返回用户列表
     */
    companion object {
        // localStorage 中使用的键名
        private const val DB_KEY = "kmpcmp_users_data"

        /**
         * 创建一个新的空内存数据库，并执行 Schema 建表。
         *
         * 注意：这里总是创建新数据库，不尝试从二进制恢复。
         * 旧数据通过 [loadUsers] 读取后重新 INSERT 恢复。
         */
        suspend fun create(schema: SqlSchema): PersistedJsSqlDriver {
            // initSqlJs 是 SQLDelight 提供的外部函数，返回一个 Promise<SqlJsStatic>
            // 关于 `asDynamic()`：
            // - `asDynamic()` 把一个有静态 Kotlin 类型的值视为 `dynamic`，也就是放弃编译期类型检查，
            //   允许直接以任意属性访问或函数调用的方式操作该值（这些操作会被原样编译为 JS）。
            // - 在这里我们使用 `initSqlJs.asDynamic()()`：
            //     1. `initSqlJs` 在 Kotlin 中可能是以外部声明或不完全的类型暴露，无法直接以函数调用或访问某些成员；
            //     2. 调用 `asDynamic()` 后可以把它当成 JS 值直接调用（`()`），等同于在生成的 JS 中执行 `initSqlJs()`；
            //     3. 这种做法牺牲了编译期类型安全，但在没有完整 external 绑定时非常方便。
            // - 替代方案：为 `initSqlJs` 声明合适的 `external` 类型或签名，这样就可以在 Kotlin 中直接以类型安全的方式调用，而不用 `asDynamic()`。
            // 1) Kotlin/JS 编译过程要点：
            //    - Kotlin 源码会被编译成等价的 JavaScript 代码。Kotlin 局部变量、函数、表达式
            //      最终都会在生成的 JS 文件中以 var/let/const/函数等形式出现。
            //    - `js("...")` 是 Kotlin/JS 提供的插入原生 JS 字面量的方式：编译器会将字符串内部的内容
            //      直接写入生成的 JS 代码，不会对字符串内容做 Kotlin 层的静态解析或替换。
            // 2) 本处两行的协同工作：
            //    - `val ctor = sqlJs.asDynamic().Database` 在运行 Kotlin/JS 编译后的函数里，会生成一个 JS 局部绑定（例如 `var ctor = sqlJs.Database;`），
            //      也就是在生成的 JS 作用域里其实存在一个名为 `ctor` 的标识符。
            //    - `val database: Database = js("new ctor()")` 的 `js("new ctor()")` 字符串会被原样插入到同一生成函数体的 JS 中，
            //      因此运行时会执行 `new ctor()`；此时 `ctor` 指向前面生成的构造函数引用，所以可以正常 new 出实例。
            // 额外说明：为什么不能直接在 Kotlin 写 `new ctor()`？
            // - Kotlin 语言本身没有提供一个等同于 JavaScript `new` 关键字的直接语法来对一个 dynamic/外部构造函数变量
            //   做构造调用（也就是说，无法在纯 Kotlin 代码里写出 `new ctor()` 并期望编译器把它变成 JS 的 `new ctor()`）。
            // 这里再次使用 `asDynamic()`：
            // - `sqlJs` 的静态类型是 `SqlJsStatic`，但某些运行时成员（如 `Database` 构造器）
            //   可能没有在该类型的 Kotlin 定义中声明，因此我们用 `asDynamic()` 直接访问运行时属性。
            // - `sqlJs.asDynamic().Database` 在生成的 JS 中会被编译为类似 `sqlJs.Database`，并且该属性在运行时存在，
            //   因此可以将其引用赋给 `ctor` 以便随后使用 `new` 创建实例。
            // - 风险：使用 `asDynamic()` 忽略了编译期校验，访问不存在的属性或错误的调用会在运行时失败。
            // - 更稳妥的替代是为 sql.js 提供完整的 `external` Kotlin 声明，或在必要时做显式类型转换。
            // `as Promise<SqlJsStatic>`：
            // - 这里 `initSqlJs.asDynamic()()` 返回的是一个来自 JS 的 Promise（dynamic），编译器不知道其泛型类型。
            // - 使用 `as Promise<SqlJsStatic>` 是将该 dynamic 值强制转换为 Kotlin 可识别的 `Promise<SqlJsStatic>` 类型，
            //   以便随后调用 `.await()` 并将解析结果视为 `SqlJsStatic`。
            // - 这是不安全的（unchecked）转换：编译器在编译时不会验证运行时实际类型是否匹配，
            //   如果 JS 层返回的不是预期类型，会在运行时导致异常或类型错误。
            // - 替代做法：为 `initSqlJs` 提供正确的 `external` 签名（类型安全），或在处理时做运行时检查。
            val sqlJsPromise = initSqlJs.asDynamic()() as Promise<SqlJsStatic>
            val sqlJs: SqlJsStatic = sqlJsPromise.await()
            val ctor = sqlJs.asDynamic().Database
            // sqlJs.asDynamic().Database 返回的是一个 dynamic（编译期无类型信息）。若在 Kotlin 写 ctor()，
            // 那会被编译成普通函数调用（无 new），这与 JS 的构造器语义不同，很多构造函数必须用 new 才能正确工作。
            val database: Database = js("new ctor()").unsafeCast<Database>()
            
            val driver = PersistedJsSqlDriver(database)
            // 执行 SQLDelight 生成的 Schema 建表语句
            schema.create(driver)
            return driver
        }

        /**
         * 从 localStorage 读取之前保存的用户列表。
         *
         * @return 用户列表，每个元素为 (name, age) 对；如果没有数据则返回空列表
         */
        fun loadUsers(): List<Pair<String, Long>> {
            val saved = localStorage.getItem(DB_KEY) ?: return emptyList()
            if (saved.isBlank()) return emptyList()

            return saved.split(",").mapNotNull { item ->
                // 找到最后一个冒号，冒号右边是 age，左边是 name
                val colonIdx = item.lastIndexOf(':')
                if (colonIdx <= 0) return@mapNotNull null

                val escapedName = item.substring(0, colonIdx)
                // 反转移义：与 saveUsers 中的转义顺序相反
                val name = escapedName
                    .replace("\\:", ":")
                    .replace("\\,", ",")
                    .replace("\\\\", "\\")

                val age = item.substring(colonIdx + 1).toLongOrNull()
                    ?: return@mapNotNull null

                name to age
            }
        }
    }
}
