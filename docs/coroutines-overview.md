# Coroutines 概览（KMP + Compose 项目）

本文档仅说明项目中与 Kotlin Coroutines 相关的实现要点与平台差异（Android / iOS / Desktop / JS），并给出关键代码位置，便于阅读与定位。

---

## 1. 总览

- 协程依赖：在 `composeApp` 模块中使用了 `kotlinx.coroutines` 核心库，针对 Android 引入了 `kotlinx-coroutines-android`，针对桌面引入了 `kotlinx-coroutines-swing`。（参见 [composeApp/build.gradle.kts](composeApp/build.gradle.kts)）
- 项目在 commonMain 中实现了协程的示例与通用模式（suspend、Flow、StateFlow、async/await、withContext、取消等），UI 层通过 Compose 与协程配合使用（`rememberCoroutineScope`、`LaunchedEffect`、`collectAsState`）。

关键通用代码：
- 通用协程说明与工具：[composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineBasics.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineBasics.kt)
- 交互式示例（Compose 页面、rememberCoroutineScope、LaunchedEffect、collectAsState 等）：[composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineDemoScreen.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineDemoScreen.kt)

---

## 2. Android / iOS / Desktop（non-JS 平台）

实现要点：

- nonJsMain 作为多个非 JS 平台（Android / iOS / JVM/Desktop）的共享源集，提供了 `AppContent` 的 actual 实现，统一将平台差异封装起来：
  - 文件：[composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/AppContent.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/AppContent.kt)

- 数据库层使用 Room（Android / JVM / iOS 实现通过 expect/actual 提供平台数据库），数据库 DAO 返回 `Flow<T>` 用于响应式观察，写入操作为 `suspend fun`：
  - DAO 示例： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt)
  - 屏幕示例：Room 与 Compose 集成，使用 `collectAsState()` 将 `Flow` 转为 UI `State`，以及 `rememberCoroutineScope().launch { ... }` 来调用 `suspend` 写入操作： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt)

- Dispatchers / 平台差异：
  - Android: `kotlinx-coroutines-android` 提供 `Dispatchers.Main`（主线程）支持。
  - Desktop (JVM): 项目引入了 `kotlinx-coroutines-swing` 来配合 Swing/Compose Desktop 的 UI 线程模型。
  - iOS: Kotlin/Native 的调度器与主线程处理由 coroutines-core (native) 提供；commonMain 中的 `Dispatchers.Main` 在不同平台上语义可能不同，请参看 `CoroutineBasics.kt` 的注释。

---

## 3. JS / Web 平台

实现要点与注意事项：

- JS 使用 SQLDelight 的 sql.js 驱动（WASM），项目中为避免 sql.js 的 `db.export()` 与 WASM 内存共享导致的协程恢复错误（`CoroutinesInternalError`），实现了一个持久化包装器 `PersistedJsSqlDriver`：
  - 持久化驱动： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt)
  - JS 平台的 App 内容和初始化逻辑： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt)

- 关键协程点：
  - Kotlin/JS 对 `Promise` 的支持通过扩展函数 `.await()`（来自 kotlinx.coroutines）把 JS 的异步 Promise 与协程 `suspend` 无缝衔接。示例：`val sqlJs: SqlJsStatic = sqlJsPromise.await()`（见 `PersistedJsSqlDriver.create`）。
  - 数据库初始化放在 `LaunchedEffect`（Compose for Web）中执行，因而不会阻塞主线程；初始化完成后将数据库实例传入 UI。示例见 `AppContent.js.kt`。
  - 数据写入流程中，使用 `coroutineScope.launch { ... }` 在协程中执行 SQLDelight 的同步 API（sql.js 的同步调用）然后把序列化字符串保存到 `localStorage`，该保存逻辑避开了 sql.js 的二进制导出问题。

- WASM 注意事项：
  - `sql.js` 使用 WebAssembly，WASM 的线性内存在增长时会导致旧 ArrayBuffer 被标记为 detached，若 Kotlin/JS 协程在恢复时访问这些引用，会触发错误。
  - 因此代码选择绕开 `db.export()`，用纯 JS/Kotlin 字符串序列化来持久化数据（见 `PersistedJsSqlDriver.kt`）。

---

## 4. 主要模式汇总（对比）

- UI 线程与调度器：
  - Android: `Dispatchers.Main` 明确映射到 Android 主线程（需要 `kotlinx-coroutines-android`）。
  - Desktop: 使用 `kotlinx-coroutines-swing` 或 Compose Desktop 自身对主线程的适配。
  - JS: `Dispatchers.Main` 在 JS 环境的语义与实现与 JVM 不同，很多时候等同于 `Default`，但通过 `LaunchedEffect` / `rememberCoroutineScope` 可以安全地在 UI 生命周期内使用协程。
  - iOS: Kotlin/Native 的 `Dispatchers.Main` 需要对应平台支持（视 kotlinx-coroutines 版本与运行时环境），commonMain 注释中给出注意事项。

- 异步互操作：
  - Kotlin/JS 与 Promise -> 使用 `.await()`。
  - Kotlin/native 与平台回调/Objective-C/Swift 的互操作需注意线程约束（UI 更新必须回到主线程）。

- 数据层：
  - Room（non-js）：DAO 返回 `Flow`，写入为 `suspend`。Compose 层通过 `collectAsState` 与 `rememberCoroutineScope` 进行交互。
  - SQLDelight + sql.js（js）：由于 WASM/协程恢复问题，采取字符串化持久化 + 重新插入恢复的策略。

---

## 5. 我在代码中添加/补充的注释

为帮助定位与阅读，我在若干关键文件顶部添加了指向本文档的短注释（不改变业务逻辑）：

- [composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineBasics.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/coroutines/CoroutineBasics.kt)
- [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt)
- [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt)
- [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt)

这些注释均为单行参考提示，指向本文档以便快速跳转阅读。

---

## 6. 建议与注意事项

- 如果需要将 `Dispatchers.Main` 在 iOS/JS 上行为统一（例如在测试或特殊调度器下），请查看 kotlinx.coroutines 的平台文档并在 Gradle 中按需添加对应依赖。
- 对于 sql.js 的更稳妥处理：考虑为 sql.js 提供更完整的 external 声明（Kotlin/JS），避免频繁使用 `asDynamic()`/`js(...)`；若需导出二进制快照，推荐在单独的 Worker/线程中完成并使用可序列化中间格式，避免协程恢复时触碰 detached buffer。

---

如需我：
- 把文档内容扩展为更详尽的章节（例如流程图、代码片段、定位到行号的引用），我可以继续完善；
- 或在代码中将注释扩展成更详细的行内解释并运行项目测试（需要我运行构建/测试），我也可以继续操作。