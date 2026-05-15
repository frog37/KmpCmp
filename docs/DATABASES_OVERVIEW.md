**数据库实现概览（从入口 UI 文件开始）**

**关于本文件**

- **来源**：本文件为人工整理撰写（由开发助手机器人/维护者基于对项目源码、生成的 Room schema JSON 与 SQLDelight 生成代码的阅读与分析汇总而成），并非由构建工具自动输出。文中引用的 schema/源文件路径均来自项目源码与生成产物。
- **用途**：为开发者与维护者提供「从 UI 入口到数据库实现」的快速概览，说明各平台的驱动、持久化策略、主要表结构与 CRUD 实现位置，便于审查、调试与迁移决策。

**Entry UI**

- **非 JS 入口（共享/桌面/Android/iOS 通用界面）**：应用默认在 common/non-js 层布局 UI，入口文件为 [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/AppContent.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/AppContent.kt#L1)。该文件在界面中调用 `getDatabase()` 并展示 `RoomDemoScreen`：

  - `getDatabase()` 声明/实现位置（expect/actual）： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.kt#L1)（expect），以及各平台的 `actual` 实现：
    - Android: [composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt#L1)
    - iOS: [composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt#L1)
    - JVM: [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt](../composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt#L1)
  - Room UI 屏幕实现： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/RoomDemoScreen.kt#L1)

**从 UI 到数据库：流程说明**

- 非 JS 路线：`AppContent.kt` → 调用 `getDatabase()`（expect）→ 各平台的 `DatabaseBuilder` 返回 `AppDatabase`（Room 实例）→ UI 使用 `userDao()` / `userDao.getAllUsers()` 等。

**Tables**

- **users**: 主表
  - **字段**:
    - **id**: INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL
    - **name**: TEXT NOT NULL
    - **age**: INTEGER NOT NULL
  - **来源**: Room 自动生成的 schema
    - 参考： [composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json](../composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json#L1-L40)
  - **实体定义**: [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/User.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/User.kt#L1-L40)

**Non-JS (Android / iOS / JVM / Desktop) — Room + BundledSQLiteDriver**

- **DB 声明**: Room 在 common/nonJs 中通过 `AppDatabase` 声明实体与 DAO。
  - 参考： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt#L1-L80)
- **DAO（CRUD 接口）**:
  - 插入: `@Insert suspend fun insert(user: User)`
  - 查询: `@Query("SELECT * FROM users") fun getAllUsers(): Flow<List<User>>`
  - 参考： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt#L1-L60)
- **实现要点**:
  - Room 是注解驱动：编译期生成 SQL 与实现类（如 `UserDao_Impl`），运行时把 SQL 交给底层 SQLite 驱动执行。
  - 平台上通过 `DatabaseBuilder` 实例化并通过 `.setDriver(BundledSQLiteDriver())` 指定驱动。
    - Android: [composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt#L1-L120)
    - iOS: [composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt#L1-L200)
    - JVM: [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt](../composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt#L1-L120)
  - **BundledSQLiteDriver** 的作用：把 SQLite 编译进应用（或运行时库），保证跨平台行为一致并可直接读写磁盘文件。
- **CRUD 流程（示例）**:
  - 插入（Android/iOS/JVM）:
    - UI 调用 `getDatabase().userDao().insert(User(name = "张三", age = 30))`（协程中执行）
    - Room 生成的实现把 SQL `INSERT INTO users(name, age) VALUES (?, ?)` 交给 SQLite 驱动执行并持久化到文件。
  - 查询（响应式）:
    - UI 订阅 `userDao().getAllUsers()` 得到 `Flow<List<User>>`，Room 内部监测表变更并发射新数据，Compose 自动刷新。

**平台实现细节（要点与关键文件）**

- **Android (Room + BundledSQLiteDriver)**

  - 实现： [composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt#L1)
  - 要点：使用 `androidContext.getDatabasePath("my_app.db")` 获取沙盒路径，并调用 `Room.databaseBuilder(...).setDriver(BundledSQLiteDriver()).build()`。
- **iOS (Kotlin/Native + Room + BundledSQLiteDriver)**

  - 实现： [composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt#L1)
  - 要点：直接传入文件路径 `NSHomeDirectory() + "/my_app.db"` 并使用 `factory = { AppDatabaseCtor.initialize() }`；本项目同样使用 `BundledSQLiteDriver()`。
- **桌面/JVM (Room + BundledSQLiteDriver)**

  - 实现： [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt](../composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt#L1)
  - 要点：将数据库写入 `user.home/.local/share/my_app.db` 并确保目录存在，使用 `factory` 初始化并设置 `BundledSQLiteDriver()`。
- **跨平台 Room 定义（common/non-js）**

  - 数据库声明与 DAO： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt#L1), [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt#L1)
  - 构造器 expect/actual： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabaseConstructor.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabaseConstructor.kt#L1)

**关于 Room 与 BundledSQLiteDriver（简述）**

- **Room:** 一个编译时注解驱动的 ORM 层，负责从 `@Entity`/`@Dao`/`@Query` 生成 SQL 与运行时代码，但不包含具体 SQLite 实现，运行时需要底层驱动来执行 SQL。
- **BundledSQLiteDriver:** 把 SQLite 实现以库形式打包到运行时/应用中，保证不同设备/平台使用一致的 SQLite 版本；可以在 Android、iOS、JVM 等平台使用以避免系统 SQLite 版本差异导致的问题。
- **iOS 是否需要 BundledSQLiteDriver？**
  - 不强制：iOS 可以直接使用系统自带 SQLite，但本项目选择使用 `BundledSQLiteDriver()` 来保证跨平台行为一致性（见 iOS 的 `DatabaseBuilder.ios.kt`）。

**关于 Room schema JSON（1.json）**

- **文件位置**: [composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json](composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json#L1-L40)
- **作用**: 记录编译时导出的 Room 数据库结构（entities、fields、primaryKey、identityHash 等），用于文档化数据库模式并在迁移/测试时校验当前数据库是否与期望 schema 匹配。
- **来源**: 自动生成 — 由 Android Room 在编译阶段（当在 Gradle 中启用 schema export 时）导出到项目的 `schemas` 目录，而不是手写文件。
- **是否可删除**: 不建议随意删除；该文件用于迁移验证与历史记录。若确实不需要，可在 Gradle/Room 配置中关闭 schema 导出（例如移除或修改 `room.schemaLocation` / 注解处理器参数）。
- **补充说明**: `identityHash` 是 Room 根据当前实体与索引等信息计算的哈希值，用于快速检测 schema 是否一致；若修改实体请确保对应的迁移或重新导出 schema。


---



**SqlDriver 与 WebDatabase 说明**

- **SqlDriver（`app.cash.sqldelight.db.SqlDriver`）是什么？**

  - `SqlDriver` 是 SQLDelight 定义的底层数据库驱动接口，负责执行 SQL（执行语句、查询、事务、预编译语句、游标等）。
  - 在不同平台上，`SqlDriver` 有不同的实现：浏览器平台常用 `JsSqlDriver`（基于 sql.js），其他平台可使用 JVM/Native 的实现或由库（例如 sql.js 的包装、或基于 SQLite 的驱动）提供。
  - 在本项目中，JS 平台通过 `PersistedJsSqlDriver` 封装并最终委托给 `JsSqlDriver`：
    - 实现： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1-L240)
    - 作用：在内存 sql.js 数据库上执行 SQLDelight 的驱动调用，并在应用层实现把 users 表序列化到 `localStorage` 的持久化策略。
- **WebDatabase（SQLDelight 生成）是什么？**

  - `WebDatabase` 是 SQLDelight 根据 `.sq` 或 schema 在编译时为当前数据库生成的接口（和实现类）。它是一个类型安全的数据库 API：包含用于访问各表的 `*Queries` 对象（例如 `UserQueries` / `userQueries`）、以及 `Companion` 对象暴露 `Schema`（`SqlSchema`）和一个 `invoke(driver: SqlDriver)` 构造器。
  - 生成位置（示例）： [composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/WebDatabase.kt](../composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/WebDatabase.kt#L1-L40)
  - 运行时用法示例：
    - 创建 `SqlDriver`（本项目的 `PersistedJsSqlDriver.create(WebDatabase.Schema)`）
    - 调用 `WebDatabase(persistedDriver)` 获得类型安全的 `WebDatabase` 实例，之后通过 `database.userQueries.insertUser(...)` / `selectAll()` 等访问数据库。（见 UI： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1-L120)）
- **两者的关系与本项目中的角色**

  - `SqlDriver`：底层抽象，提供执行 SQL 的能力。JS 平台需要一个实现（`JsSqlDriver` / `PersistedJsSqlDriver`）来让 SQLDelight 的生成代码能执行 SQL。
  - `WebDatabase`：生成的高层 API，调用 `SqlDriver` 完成具体的 SQL 操作。开发者直接使用 `WebDatabase` 暴露的 `*Queries` 来做 CRUD，而无需手写 SQL。

**什么是 sql.js？以及它在本项目中的角色**

- **sql.js 是什么？**

  - `sql.js` 是将 SQLite 移植到 Web 平台的一种实现，通常以 WebAssembly (WASM) 或纯 JavaScript 形式运行，允许在浏览器中创建内存或持久化的 SQLite 数据库并执行标准 SQL。
  - 优点：在浏览器提供完整的 SQLite 功能集；缺点：通常运行在内存（需要手动导出/持久化），且与 WASM 的内存交互需谨慎（例如频繁调用 `db.export()` 可能触发内存复制或平台限制）。
- **在本项目中如何使用 sql.js？**

  - JS 平台的 `PersistedJsSqlDriver` 使用 `initSqlJs()` / `Database()` 创建一个基于 `sql.js` 的内存数据库实例，然后把该实例包装为 SQLDelight 可用的 `SqlDriver`（见实现）：[composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1-L240)

**WebDatabase 是直接读取我们写好的表吗？我们写好的表在哪里？**

- **WebDatabase 与表的关系**

  - `WebDatabase` 本质上是 SQLDelight 为你生成的类型安全 API；它并不直接“读取磁盘文件”，读取/写入由底层的 `SqlDriver`执行。
  - 运行时流程：
    1. 通过 `WebDatabase.Schema.create(driver)`（生成代码中的 `Schema.create`）把 `CREATE TABLE ...` 语句在驱动上执行，创建运行时表。
    2. `WebDatabase` 的 `userQueries` 等方法调用会将 SQL 命令发送到 `SqlDriver`，由 `sql.js`（如果是 JS 平台）执行这些语句并返回结果。
- **“我们写好的表”在哪里定义？**

  - JS（SQLDelight）：表定义最终体现在 SQLDelight 的生成代码中（`WebDatabaseImpl.Schema.create`），生成代码位置在：
    - [composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/composeApp/WebDatabaseImpl.kt](../composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/composeApp/WebDatabaseImpl.kt#L1-L200)（其中有 `driver.execute(... 'CREATE TABLE users (...)')`）
  - 源定义（开发者编写的位置）通常是 SQLDelight 的 `.sq` 文件（例如 `src/commonMain/sqldelight`）。如果源码目录未包含显式 `.sq`（本仓库中部分表可能由生成流程或工具同步生成），可以直接查看生成的 `WebDatabaseImpl.Schema.create` 以确认运行时执行的 `CREATE TABLE` 语句。


**补充建议**

- 如果想查看或变更 JS 平台的表结构，优先修改 SQLDelight 的 `.sq` 源文件并重新编译，以确保生成的 `WebDatabase` 与 `Schema` 保持一致；不要直接编辑生成目录下的文件。

**谁生成 `build/generated/sqldelight/.../WebDatabaseImpl.kt`？**

- 生成者：由 SQLDelight 的 Gradle 插件（插件 id: `app.cash.sqldelight`）在构建时生成。插件在编译阶段读取 SQLDelight 的源（`.sq` 文件或模块配置）并产生类型安全的 Kotlin 接口与实现（例如 `WebDatabase.kt`, `WebDatabaseImpl.kt`, `UserQueries.kt`, `Users.kt` 等）。

- 配置位置：该模块对 SQLDelight 的启用与数据库声明可见于 [composeApp/build.gradle.kts](../composeApp/build.gradle.kts#L1-L260)（`plugins { ... alias(libs.plugins.sqldelight) }` 与 `sqldelight { databases { create("WebDatabase") { ... } } }` 配置）。

- 生成位置：生成文件位于 `build/generated/sqldelight/code/WebDatabase/...`，例如 [composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/composeApp/WebDatabaseImpl.kt](../composeApp/build/generated/sqldelight/code/WebDatabase/com/example/kmpcmp/webdb/composeApp/WebDatabaseImpl.kt#L1-L200)。

- 注意：这些文件是构建产物——不要手工修改。若需变更表或查询，应修改源 `.sq` 或 Gradle 中的 SQLDelight 配置，然后重新运行 Gradle 构建以生成更新后的代码。

**JS 端的数据库持久化是如何实现的？**

- 概述：JS 平台使用 SQLDelight 的 `sqljs` 驱动在浏览器中运行 SQLite（WASM）。由于直接导出/恢复整个 `sql.js` 二进制快照（`db.export()`）在 Kotlin/JS 协程环境下可能导致 WASM 内存引用问题（见仓库中对该崩溃问题的讨论），本项目采用更安全可靠的策略：只序列化 `users` 表的行数据为文本，存入 `localStorage`，并在页面启动时重新插入到新创建的内存数据库中。

- 实现要点（代码引用）：
  - 持久化包装：`PersistedJsSqlDriver`（文件： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1-L240)）
    - `create(schema: SqlSchema)`：通过 `initSqlJs()` 初始化 `sql.js`，用 `new Database()` 创建内存 `Database`，再用 `schema.create(driver)` 在驱动上执行 `CREATE TABLE` 建表语句，返回封装的 `PersistedJsSqlDriver` 实例。
    - `saveUsers(users: List<Pair<String, Long>>)`: 把 `users` 列表序列化为 `name:age,name2:age2`（对 `name` 中的 `\`, `,`, `:` 做转义），并写入 `localStorage`，键名为 `kmpcmp_users_data`。
    - `loadUsers()`：从 `localStorage` 读取该键的内容，反转义并解析为 `(name, age)` 列表以返回。
    - 设计理由：绕过 `db.export()`，避免 WASM 内存/协程交互导致的崩溃，同时实现简单可靠的持久化。

  - UI 启动与持久化流程：`AppContent.js.kt`（文件： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1-L240)）
    1. LaunchedEffect 内调用 `PersistedJsSqlDriver.create(WebDatabase.Schema)` 创建新内存数据库并执行建表。
    2. 调用 `PersistedJsSqlDriver.loadUsers()` 读取 `localStorage` 中以前保存的用户数据，并逐条调用 `db.userQueries.insertUser(name, age)` 恢复数据。
    3. UI 的新增/删除操作通过 `database.userQueries.insertUser(...)` / `deleteUserById(...)` 修改数据库后，会读取当前表数据并调用 `driver?.saveUsers(allUsers)` 将最新数据序列化回 `localStorage`，完成持久化。

- 优点与权衡：
  - 优点：实现简单、避免了 WASM 内存导出/导入的复杂性与潜在崩溃；与 Kotlin 协程兼容。
  - 缺点：只针对 `users` 表做了逐行持久化（需要在代码中显式维护要持久化的表），恢复时需要逐条 INSERT，性能与幂等性需注意；若需要更完整或更高性能的恢复，可考虑用 `IndexedDB` 存储 `db.export()` 的二进制快照，但这需要处理 WASM 内存与协程兼容性问题或使用工作线程。

***


**Entry UI**

- **JS/Web 入口（浏览器/网页）**：JS 平台入口为 [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1)。该文件使用 `PersistedJsSqlDriver.create(WebDatabase.Schema)` 初始化 SQLDelight 驱动并展示 `SqlDelightDemoScreen`：

  - SQLDelight 驱动与持久化： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1)

**从 UI 到数据库：流程说明**

- JS 路线：`AppContent.js.kt` → 使用 `PersistedJsSqlDriver.create(schema)` 创建 `SqlDriver` → `WebDatabase(driver)` 创建 SQLDelight 数据库实例 → UI 使用 `database.userQueries` 执行查询与写入。

**JS（浏览器） — SQLDelight + sql.js + 自定义持久化**

- **生成的 DB/Queries**: SQLDelight 为 JS 生成 `WebDatabase` 与 `UserQueries`，接口方法如 `selectAll()`, `insertUser(name, age)`, `deleteUserById(id)`。
  - UI 使用示例： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1-L220)
- **持久化实现**: `PersistedJsSqlDriver`（包装 `JsSqlDriver`）把用户数据以简单文本序列化到 `localStorage`。
  - 文件： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1-L240)
  - 关键点：
    - `saveUsers(users: List<Pair<String, Long>>)`：将用户列表序列化为 `name:age,name2:age2`，保存到 `localStorage` 的键 `kmpcmp_users_data`。
    - `loadUsers()`：从 `localStorage` 读取并反序列化为 `(name, age)` 列表，通常在页面启动时用于向新创建的内存数据库重新 INSERT 恢复旧数据。
    - `create(schema: SqlSchema)`：通过 `initSqlJs()` 创建内存 `Database`，执行 `schema.create(driver)` 建表；旧数据由 `loadUsers()` 读出后再逐条插入以恢复。
- **JS CRUD 流程（示例）**:
  - 启动：`PersistedJsSqlDriver.create(WebDatabase.Schema)` → 新建内存 DB 并执行建表 → 调用 `PersistedJsSqlDriver.loadUsers()` 把旧数据重新插入。
  - 插入/删除/更新：通过 `database.userQueries.insertUser(...)` / `deleteUserById(...)` 等方法修改数据库，随后调用 `driver.saveUsers(database.userQueries.selectAll())` 将当前用户表序列化并保存到 localStorage。

**平台实现细节（要点与关键文件）**

- **JS/Web (SQLDelight + sql.js)**

  - SQLDelight 接口与生成代码：生成代码位置在 `build/generated/sqldelight/.../WebDatabase`（编译生成）。
  - 驱动实现与持久化： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1)
  - UI 使用： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1)

**参考位置（快速跳转）**

- `AppDatabase` (Room): [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt#L1-L80)
- `User` 实体: [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/User.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/User.kt#L1-L40)
- `UserDao` (CRUD 接口): [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt](../composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt#L1-L60)
- Room schema (生成): [composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json](../composeApp/schemas/com.example.kmpcmp.room.AppDatabase/1.json#L1-L40)
- Android DBBuilder: [composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt#L1-L120)
- iOS DBBuilder: [composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt#L1-L200)
- JVM DBBuilder: [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt](../composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt#L1-L120)
- JS 持久化: [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1-L240)

**注意与建议**

- JS: 采用将表数据序列化到 `localStorage` 的方案避免了直接使用 `db.export()` 导致的 WASM 内存问题，但存在数据恢复时需要逐条 INSERT 的性能与幂等性注意（可能出现 `table users already exists` 错误，如果用二进制恢复需谨慎）。
- Room: 保证所有平台都使用 `BundledSQLiteDriver()` 可以减少不同平台间 SQLite 行为差异导致的问题。

如果你需要，我可以：

- 把 `DATABASES_OVERVIEW.md` 中的每一段内容插入到对应源码处作为注释（非自动生成文件除外）；
- 生成一个按文件索引的更详细表格，列出每个 CRUD SQL 语句的具体实现位置并摘录语句。
