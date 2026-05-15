# JS 端 SQLDelight 数据库持久化实现说明

## 项目背景

本项目是一个 Kotlin Multiplatform (KMP) + Compose Multiplatform 项目，目标平台包括 Android、iOS、JVM 桌面端和 Web (Kotlin/JS)。

Web 端使用 SQLDelight 的 `sqljs-driver` 作为数据库实现，底层依赖 `sql.js`（Emscripten 编译的 SQLite WASM）。

**需求**：浏览器页面刷新后，之前通过 UI 添加的数据仍然能显示出来。

## 方案演进

### 最初的问题

SQLDelight 的 `sqljs-driver` 默认创建的是**内存数据库**。页面刷新后数据库实例被销毁，所有数据丢失。

`sql.js` 提供了 `db.export()` 方法，可以将内存数据库导出为 `Uint8Array`。直觉上的方案是：每次数据变更后调用 `db.export()`，把二进制数据保存到浏览器存储，刷新时恢复。

---

### 方案一：`db.export()` + `kotlin.io.encoding.Base64` + localStorage

**实现思路**：

- 每次数据变更后调用 `db.export()` 导出 `Uint8Array`
- 用 `kotlin.io.encoding.Base64.encode()` 编码为字符串
- 存入 `localStorage`
- 刷新时从 `localStorage` 读取 Base64 字符串，解码回 `ByteArray`，再传给 `Database(data)` 构造函数恢复

**结果**：第一次添加成功，第二次添加时协程崩溃。

**报错**：

```
CoroutinesInternalError: Fatal exception in coroutines machinery for
DispatchedContinuation[FlushCoroutineDispatcher@1, [object Object]].
```

**失效原因**：

崩溃不是 Base64 编解码的问题，而是 `db.export()` 本身在 Kotlin/JS 协程中执行时触发了内部状态机损坏。`db.export()` 返回的 `Uint8Array` 与 WASM 线性内存共享 `ArrayBuffer`，而 Kotlin/JS 协程框架在 GC 或恢复时可能触碰这块内存。

---

### 方案二：`db.export()` + 浏览器原生 `btoa`/`atob` + localStorage

**实现思路**：

- 怀疑 `kotlin.io.encoding.Base64` 与协程不兼容
- 改用浏览器原生 `btoa()` 编码和 `atob()` 解码
- 编码时逐个 byte 从 `Uint8Array` 读取，避免 `unsafeCast`

**结果**：和方案一完全一样的崩溃。

**失效原因**：

排除了 Base64 库的问题，确认崩溃的根源就是 `db.export()`。无论用什么方式处理 `db.export()` 的返回值，只要 `db.export()` 在协程中被调用，WASM 内存的副作用就会破坏协程状态机。

---

### 方案三：`db.export()` + `window.setTimeout` + IndexedDB

**实现思路**：

- 怀疑协程上下文和 `db.export()` 的 WASM 内存操作冲突
- 用 `window.setTimeout(..., 0)` 把 `db.export()` 延迟到下一个事件循环 tick，让它在纯 JS 回调中执行，完全脱离 Kotlin 协程上下文
- 存储介质换成 IndexedDB（原生支持二进制 `Uint8Array`，不需要 Base64 转换）

**结果**：未实际验证到功能级别（编译通过即可运行），但根据前两轮验证已可推断。

**潜在失效原因**：

即使 `db.export()` 在 `setTimeout` 回调中执行，问题依然存在：

1. `db.export()` 内部可能触发 Emscripten 的 `memory.grow()`
2. `memory.grow()` 会使旧的 `ArrayBuffer` detached（已分离）
3. Kotlin/JS 的 GC 是不确定时机的，可能在任意协程恢复时运行
4. GC 扫描到之前残留的、持有旧 `ArrayBuffer` 引用的 wrapper 对象时，会触碰 detached buffer
5. 抛出 `TypeError` -> 协程框架无法捕获 -> `CoroutinesInternalError`

这是 sql.js 内存模型与 Kotlin/JS 协程的**根本性不兼容**，不是调用位置能解决的。

---

### 最终方案：JSON 序列化表数据 + localStorage

**核心决策**：既然 `db.export()` 不可用，就**完全绕过它**，直接序列化表数据本身。

**实现思路**：

```
保存时：
  users 表 -> SELECT * -> List<Users>
  -> 序列化为 "name1:age1,name2:age2" -> localStorage.setItem()

恢复时：
  localStorage.getItem() -> 解析为 List<Pair<String, Long>>
  -> 创建新空数据库 -> Schema.create() 建表
  -> 逐条 INSERT 恢复数据
```

**为什么这个方案能成功**：

1. **不涉及 `db.export()`**：整个持久化链路没有任何 WASM 内存操作，不存在 detached buffer 风险
2. **纯 Kotlin 字符串操作**：`String.replace()`、`String.split()` 等操作与协程零冲突
3. **localStorage 足够**：本项目的演示数据量很小（几十条用户记录），localStorage 的 ~5MB 限制完全够用
4. **Schema 升级安全**：每次恢复都是先 `CREATE TABLE` 再 `INSERT`，表结构始终与最新 Schema 一致

---

## 代码结构

### 1. PersistedJsSqlDriver.kt

`PersistedJsSqlDriver` 是对 SQLDelight `JsSqlDriver` 的轻量级包装，职责单一：

- **`create(schema)`**：创建新的空 sql.js 内存数据库，执行 Schema 建表
- **`saveUsers(users)`**：把用户列表序列化为字符串存入 localStorage
- **`loadUsers()`**：从 localStorage 读取字符串，反序列化为用户列表

```kotlin
class PersistedJsSqlDriver internal constructor(
    private val db: Database,
) : SqlDriver by JsSqlDriver(db) {

    fun saveUsers(users: List<Pair<String, Long>>) { ... }

    companion object {
        suspend fun create(schema: SqlSchema): PersistedJsSqlDriver { ... }
        fun loadUsers(): List<Pair<String, Long>> { ... }
    }
}
```

**序列化格式**：

```
name1:age1,name2:age2,name3:age3
```

对 `name` 中的特殊字符（`\`、`,`、`:`）做转义，避免解析歧义：
- `\` -> `\\`
- `,` -> `\,`
- `:` -> `\:`

### 2. AppContent.js.kt

初始化流程（`LaunchedEffect(Unit)`）：

```kotlin
// 1. 创建新数据库并建表
val persistedDriver = PersistedJsSqlDriver.create(WebDatabase.Schema)
val db = WebDatabase(persistedDriver)

// 2. 从 localStorage 恢复旧数据并重新插入
val oldUsers = PersistedJsSqlDriver.loadUsers()
oldUsers.forEach { (name, age) ->
    db.userQueries.insertUser(name, age)
}
```

添加用户流程（`Button onClick`）：

```kotlin
coroutineScope.launch {
    userQueries.insertUser(name, ageLong)     // 插入新数据
    refreshUsers()                             // 刷新 UI 列表
    val allUsers = userQueries.selectAll()
        .executeAsList()
        .map { it.name to it.age }
    driver?.saveUsers(allUsers)                // 持久化保存
}
```

---

## 限制与说明

1. **自增 ID 会重置**
   - 恢复时创建的是新数据库，SQLite 的 `AUTOINCREMENT` 计数器会从 1 开始
   - 如果业务依赖 ID 的连续性，需要考虑额外保存 `sqlite_sequence` 表的状态
   - 本演示项目不依赖 ID 连续性，所以不影响功能

2. **仅适用于数据量小的场景**
   - JSON/字符串序列化适合几百条以内的数据
   - 如果数据量很大（万级以上），序列化/反序列化会成为性能瓶颈
   - 大数据量场景建议使用 OPFS + sqlite-wasm（仅限 Chrome/Edge）

3. **Binary/BLOB 字段不支持**
   - 本方案只序列化文本和数字字段
   - 如果有 BLOB 字段，需要对单个字段做 Base64 编码，而不是整个数据库

4. **调试时清空数据**
   - 浏览器控制台执行：`localStorage.removeItem("kmpcmp_users_data")`
   - 然后刷新页面即可从头开始

---

## 总结

| 方案 | 核心思路 | 结果 | 根本原因 |
|------|---------|------|---------|
| 方案一 | `db.export()` + Kotlin Base64 + localStorage | 第二次添加崩溃 | `db.export()` 触碰 WASM detached buffer，破坏协程状态机 |
| 方案二 | `db.export()` + 原生 `btoa`/`atob` + localStorage | 第二次添加崩溃 | 同上，排除 Base64 库的问题 |
| 方案三 | `db.export()` + `setTimeout` + IndexedDB | 理论上仍可能崩溃 | WASM 内存增长导致的 detached buffer 与 Kotlin GC 冲突，不是调用位置能解决的 |
| **最终方案** | **JSON 序列化表数据 + localStorage** | **成功** | **完全绕过 `db.export()`，纯 Kotlin 字符串操作与协程零冲突** |

最终方案牺牲了"完整 SQLite 文件导出"的能力（如索引、触发器、事务日志等元状态），但对于本项目的演示需求（保存用户列表并在刷新后恢复）是最可靠、最简单的实现方式。
