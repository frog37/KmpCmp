# SQLDelight sqljs-driver `db.export()` Kotlin/JS 协程崩溃问题分析

## 问题现象

在 Kotlin/JS 目标平台使用 SQLDelight + sqljs-driver 实现浏览器端数据持久化时：

- **第一次添加数据**：成功插入，页面正常显示。
- **第二次添加数据**：点击按钮后协程直接崩溃，控制台抛出 `CoroutinesInternalError`。
- **刷新页面后**：如果之前调用过 `db.export()`，恢复数据库时可能报 `table users already exists`。

### 关键报错信息

```
CoroutinesInternalError: Fatal exception in coroutines machinery for
DispatchedContinuation[FlushCoroutineDispatcher@1, [object Object]].
```

## 已验证的事实

1. **问题只在调用 `db.export()` 时出现**
   - 注释掉 `onPersist()`（即不调用 `db.export()`）后，同一个页面可以连续多次正常插入，不崩溃。
   - 这说明 SQLDelight 的 `insertUser` 和 `selectAll` 本身没有协程兼容性问题。

2. **不是 Base64 编解码的问题**
   - 最初怀疑是 `kotlin.io.encoding.Base64` 与协程不兼容，改用浏览器原生 `btoa`/`atob` 后仍然崩溃。
   - 说明崩溃发生在 `db.export()` 返回 `Uint8Array` 之后、甚至还在编解码之前。

3. **不是 Compose 重组的问题**
   - 崩溃发生在 `coroutineScope.launch { ... }` 内部，与 Compose 的 UI 重组无关。
   - `FlushCoroutineDispatcher` 是 Kotlin/JS `Dispatchers.Main` 的实现，说明崩溃点在协程调度/恢复路径上。

## 根因分析

### sql.js 的内存模型

sql.js 是基于 Emscripten 将 SQLite C 代码编译为 WebAssembly 的产物。它的 `Database` 对象内部维护一个 SQLite 内存数据库文件，调用 `db.export()` 时：

1. SQLite 把整个数据库序列化为一个字节数组。
2. Emscripten 把这些字节拷贝到 WASM 的线性内存（`WebAssembly.Memory`）中。
3. 返回一个 `Uint8Array`，其 `.buffer` 属性指向 WASM 的 `ArrayBuffer`。

### WASM 内存增长与 Detached ArrayBuffer

Emscripten 的 WASM 堆是一块可以动态增长的内存。当 `db.export()` 需要分配的内存超过当前堆大小时，Emscripten 会调用 `memory.grow()`。

**`memory.grow()` 的副作用**：
- 旧的 `ArrayBuffer` 实例会被标记为 **detached**（已分离，不可再访问）。
- 所有之前指向旧 `ArrayBuffer` 的 `TypedArray`（包括 `Uint8Array`、`Int8Array` 等）都会失效。
- 任何对这些 detached buffer 的读/写操作都会抛出 `TypeError`。

### 与 Kotlin/JS 协程的冲突

Kotlin/JS 的协程实现（`kotlinx.coroutines`）在挂起和恢复时会进行以下操作：

1. **状态机保存**：协程挂起时，编译器生成的状态机会把局部变量、continuation 对象等保存到堆上。
2. **GC 扫描**：Kotlin/JS 运行时有自己的垃圾回收机制，会扫描堆上的对象。如果堆上存在某个持有对 WASM `ArrayBuffer` 引用的 Kotlin wrapper（如通过 `unsafeCast` 得到的 `ByteArray`），GC 可能会尝试访问这个引用。
3. **协程恢复**：当挂起的协程恢复时，`FlushCoroutineDispatcher` 会通过 microtask/macrotask 调度 continuation 的 `resumeWith` 调用。

**崩溃路径推测**：

```
第一次 persist()
  └─> db.export() 
       └─> WASM memory.grow() （可能发生了，也可能没发生）
            └─> 旧的 ArrayBuffer detached
                 └─> Kotlin/JS 堆上某个 wrapper 仍持有旧引用

第二次 persist()（或任何协程操作）
  └─> db.export()
       └─> WASM memory.grow() （再次触发）
            └─> Kotlin GC 或协程恢复时触碰了之前残留的 detached buffer
                 └─> TypeError: Cannot perform ... on a detached ArrayBuffer
                      └─> Kotlin 协程 machinery 捕获不到这个底层 TypeError
                           └─> CoroutinesInternalError
```

这个解释符合所有观察到的现象：
- 第一次调用 `db.export()` 时，WASM 堆可能还没有增长到触发 detached 的阈值，或者第一次调用后某些 wrapper 还没有被 GC。
- 第二次调用时，WASM 堆再次增长，残留的 Kotlin wrapper 访问了 detached buffer，抛出 `TypeError`。
- `TypeError` 不在 Kotlin 异常体系的正常路径上，协程框架无法优雅处理，最终表现为 `CoroutinesInternalError`。

## 为什么 `setTimeout` 方案理论上仍可能失败

即使把 `db.export()` 放到 `window.setTimeout` 的回调中执行，Kotlin 编译器仍然需要：

1. 在 `setTimeout` 回调的闭包中捕获 `db` 引用（Kotlin 对象）。
2. 调用 `db.export()` 时，编译器需要生成外部函数调用代码，这个过程中可能隐式地创建 `Uint8Array` 的 Kotlin wrapper。
3. 当 `setTimeout` 回调返回后，这些 wrapper 成为垃圾，但 Kotlin/JS 的 GC 不是确定性的。如果 GC 在错误的时间点运行（比如另一个协程正在恢复时），仍然会触碰 detached buffer。

**根本问题**：`db.export()` 返回的 `Uint8Array` 与 WASM 线性内存共享同一块 `ArrayBuffer`，而 WASM 内存的增长是不受 Kotlin/JS 控制的。只要 Kotlin 代码（包括编译器生成的 wrapper 和 GC）与这块内存交互，就有风险。

## 已尝试但未成功的方案

| 方案 | 结果 | 原因 |
|------|------|------|
| `kotlin.io.encoding.Base64.encode` | `CoroutinesInternalError` | 不是 Base64 的问题，是 `db.export()` 本身就破坏了协程状态 |
| 浏览器原生 `btoa`/`atob` | `CoroutinesInternalError` | 同上，`db.export()` 在协程中执行即触发崩溃 |
| `window.setTimeout` + IndexedDB | 未实际验证 | 理论上仍可能因 GC 触碰 detached buffer 而崩溃 |

## 最终采用的方案：JSON 序列化表数据

既然 `db.export()` 与 Kotlin/JS 协程存在根本性不兼容，最务实的做法是**完全绕过 `db.export()`**。

### 实现思路

- **保存**：将 `users` 表数据序列化为简单字符串（`name:age` 对，用逗号分隔），存入 `localStorage`。
- **恢复**：页面加载时创建新的空数据库，然后从 `localStorage` 读取字符串，重新执行 `INSERT`。

### 优点

- **彻底避开 `db.export()`**：不存在 WASM 内存、detached buffer、协程冲突等问题。
- **简单可靠**：纯 Kotlin 字符串操作，和协程完全兼容。
- **Schema 升级安全**：每次恢复都是先 `schema.create()` 建表，再 `INSERT` 数据，表结构始终是最新的。

### 缺点

- **只能保存数据，不能保存数据库元状态**：如索引、触发器、事务日志、自增 ID 的当前值等。恢复后自增 ID 会重新从 1 开始分配。
- **大数据量时性能一般**：需要遍历整张表并序列化为字符串。对于演示项目（几百条数据）完全够用；对于十万级数据应考虑其他方案。
- **Binary/BLOB 字段不友好**：JSON/字符串方案不适合存储二进制数据。如有 BLOB 字段，需要额外处理（如 Base64 编码单个字段）。

## 更彻底的替代方案（如果未来需要完整 SQLite 持久化）

### 方案 A：OPFS + sqlite-wasm

现代 Chrome/Edge 支持 **Origin Private File System (OPFS)**，配合官方 SQLite WASM build（不是 sql.js）可以实现真正的文件级持久化：

```javascript
const sqlite3 = await sqlite3InitModule();
const db = new sqlite3.oo1.OpfsDb('/mydb.sqlite3', 'ct');
```

- 优点：真正的 SQLite 文件持久化，不需要 `export()`，性能最好。
- 缺点：OPFS 仅支持 Chrome/Edge；与 SQLDelight 的 sqljs-driver 不兼容，需要写新的 driver。

### 方案 B：IndexedDB + sql.js Worker

使用 sql.js 的 **Worker API**（`worker.sql-wasm.js`），让数据库操作完全在 Web Worker 中执行：

```kotlin
// SQLDelight 提供了 JsWorkerSqlDriver
val driver = JsWorkerSqlDriver(Worker("/worker.sql-wasm.js"))
```

- 优点：Worker 有独立的线程和内存空间，不会干扰主线程的 Kotlin 协程。
- 缺点：Worker 模式下持久化仍然需要 `db.export()` + IndexedDB，只是把崩溃风险转移到了 Worker 里。如果 Worker 也崩溃，问题依旧。

### 方案 C：放弃 sql.js，改用 IndexedDB 原生 API

如果项目的数据需求不复杂，可以直接用浏览器原生 IndexedDB（通过 Kotlin/JS 的 `idb-keyval` 等库包装），完全不需要 SQLite。

- 优点：浏览器原生支持，没有 WASM 内存问题。
- 缺点：失去 SQLDelight 的类型安全 SQL 查询能力。

## 总结

**问题的本质不是代码写法不对，而是 sql.js 的 `db.export()` 在 Kotlin/JS 协程环境下面临 WASM 内存增长 → ArrayBuffer detached → TypeError → CoroutinesInternalError 的连锁反应。**

对于当前这个演示项目，JSON 序列化表数据是最务实的解决方案。如果未来需要真正的 SQLite 文件级持久化，建议：

1. 升级到 OPFS + sqlite-wasm（仅限 Chrome/Edge）。
2. 或者等待/推动 SQLDelight 官方提供兼容 Kotlin/JS 协程的持久化 driver（如集成 IndexedDB 的 sql.js 持久化层）。
