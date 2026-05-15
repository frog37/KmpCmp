**数据库实现概览**

- **Android (Room):** 使用 Room + BundledSQLiteDriver，数据库文件存放于应用沙盒（`getDatabasePath("my_app.db")`）。见实现： [composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt](composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt#L1)

- **iOS (Kotlin/Native + Room):** 使用 Room 的 iOS 变体，通过传入文件路径和 `factory = { AppDatabaseCtor.initialize() }` 初始化，数据库文件放在 `NSHomeDirectory()/my_app.db`。见实现： [composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt](composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt#L1)

- **桌面/JVM (Room):** 使用 Room + BundledSQLiteDriver，数据库文件写入 `user.home/.local/share/my_app.db`（会确保父目录存在）。见实现： [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt](composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt#L1)

- **跨平台 Room 定义（common/non-js）：** 数据库模型与 DAO 在 common 层声明，Room 会生成实现。关键文件： [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabase.kt#L1), [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/UserDao.kt#L1), [composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabaseConstructor.kt](composeApp/src/nonJsMain/kotlin/com/example/kmpcmp/room/AppDatabaseConstructor.kt#L1)

- **JS/Web (SQLDelight + sql.js):** 使用 SQLDelight 的 `sqljs` 驱动，`PersistedJsSqlDriver` 在内存数据库与 `localStorage` 之间序列化/反序列化以实现持久化；数据库 schema 由 SQLDelight 生成的接口 `WebDatabase` 提供。相关文件： [composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt#L1), [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt#L1)

**实现要点与注意事项**

- Room 在 KMP 中依赖平台差异：Android 使用 `context` 路径初始化，iOS/JVM 使用 `factory` + 传入文件路径；构造器 `AppDatabaseCtor` 在各平台生成/实现。

- SQLite 驱动：项目使用 `BundledSQLiteDriver` 在原生与 JVM 平台保证一致性；JS 使用 `sql.js`（WebAssembly）驱动。

- JS 持久化：`PersistedJsSqlDriver` 将 `sql.js` 导出的 Uint8Array 编码为 Base64 保存到 `localStorage`，并在下次启动时解码恢复数据库内容。

- 目录与权限：移动/备份数据库时注意各平台的沙盒与权限差异（Android 沙盒、iOS 应用目录、桌面用户目录）。

---

如果你希望我把我在代码里添加的注释摘录到文档中，或对特定文件做更详细的注释（例如在 DAO 或 SQL schema 处逐行说明），我可以继续完成。