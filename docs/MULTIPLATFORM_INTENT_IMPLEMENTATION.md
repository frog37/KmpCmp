# KmpCmp 跨平台 Intent 实现详解

## 目录
1. [项目概述](#项目概述)
2. [核心设计意图](#核心设计意图)
3. [Intent 导航系统](#intent-导航系统)
4. [数据库持久化系统](#数据库持久化系统)
5. [各平台实现对比](#各平台实现对比)
6. [核心代码流程](#核心代码流程)

---

## 项目概述

**KmpCmp** 是一个 Kotlin Multiplatform + Compose Multiplatform 项目，目标是在一套代码基础上为以下平台编译部署：

| 平台 | 技术栈 | 目录 | 特点 |
|------|--------|------|------|
| **Android** | Kotlin/Android API | `androidMain/` | 原生 Intent 机制、Room + BundledSQLiteDriver |
| **iOS** | Kotlin/Native + UIKit | `iosMain/` | 原生 UIApplication、NSHomeDirectory |
| **Desktop (JVM)** | Java Desktop API | `jvmMain/` | AWT Desktop 类、系统剪贴板 |
| **Web (JS)** | Kotlin/JS | `jsMain/` | Browser DOM API、localStorage |

### 公共代码结构
```
composeApp/src/
├── commonMain/           # 所有平台共享的代码
│   ├── App.kt           # 应用入口组件
│   ├── Greeting.kt      # 跨平台问候语示例
│   ├── Platform.kt      # expect 函数：getPlatform()
│   ├── AppContent.kt    # expect 函数：实际UI内容
│   ├── intent/
│   │   ├── PlatformExt.kt          # expect 函数定义
│   │   └── IntentDemoScreen.kt     # UI 演示屏幕
│   └── nav/
├── androidMain/         # Android 特定实现
├── iosMain/            # iOS 特定实现
├── jvmMain/            # Desktop 特定实现
├── jsMain/             # Web 特定实现
└── nonJsMain/          # Android/iOS/JVM 共用逻辑
```

---

## 核心设计意图

这个项目演示了 **Kotlin Multiplatform** 中 expect/actual 机制的两大应用：

### 1️⃣ **Intent 导航系统** - 跨平台交互能力
**设计意图**：统一的接口，每个平台用最原生的方式实现。

- 打开URL (`openUrl()`)：利用各平台的浏览器启动机制
- 分享文本 (`shareText()`)：利用各平台的分享/剪贴板机制

### 2️⃣ **数据库持久化系统** - 跨平台存储能力
**设计意图**：统一的数据库 API (Room/SQLDelight)，每个平台用最优的存储路径。

- **Android/iOS/JVM**：使用 SQLDelight + Room ORM
- **Web (JS)**：使用 SQLDelight + 自定义 PersistedJsSqlDriver（localStorage 持久化）

---

## Intent 导航系统

### 公共接口定义（commonMain）

**文件**：`composeApp/src/commonMain/kotlin/com/example/kmpcmp/intent/PlatformExt.kt`

```kotlin
// 声明跨端能力，各个平台去实现具体逻辑
expect fun openUrl(url: String)
expect fun shareText(text: String)
```

**UI 演示屏幕**：`IntentDemoScreen.kt`
- 三个按钮演示不同的导航/分享场景
- 完全用 Compose 状态管理实现页面切换

---

### Android 平台实现

**文件**：`composeApp/src/androidMain/kotlin/com/example/kmpcmp/intent/PlatformExt.android.kt`

**关键特性**：
- 使用 Android 原生 `Intent` API
- 需要全局 `androidContext` 变量（在 MainActivity 中初始化）
- `Intent.ACTION_VIEW`：隐式 Intent 打开浏览器
- `Intent.ACTION_SEND`：隐式 Intent 触发系统分享面板

**Intent 类型**：
1. **Explicit Intent**：通过 Compose 状态直接切换页面（不涉及系统 Intent）
2. **Implicit Intent** (openUrl)：`ACTION_VIEW` → 系统选择可处理的 App
3. **Implicit Intent** (shareText)：`ACTION_SEND` → 系统分享选择器

---

### iOS 平台实现

**文件**：`composeApp/src/iosMain/kotlin/com/example/kmpcmp/intent/PlatformExt.ios.kt`

**关键特性**：
- 使用 iOS 原生 `UIApplication` 和 `UIActivityViewController`
- `openURL()`：使用新版 API 替代过时的方法
- `shareText()`：模态展示系统分享面板

**iOS 特有考虑**：
- 需要检查 `canOpenURL()` 避免无法处理的协议导致崩溃
- 使用 `rootViewController` 获取 UI 展示上下文

---

### JVM 平台实现

**文件**：`composeApp/src/jvmMain/kotlin/com/example/kmpcmp/intent/PlatformExt.jvm.kt`

**关键特性**：
- 使用 Java 桌面 API：`java.awt.Desktop`
- `openUrl()`：调用系统默认浏览器
- `shareText()`：复制到系统剪贴板（因为桌面端没有分享面板）

---

### Web (JS) 平台实现

**文件**：`composeApp/src/jsMain/kotlin/com/example/kmpcmp/intent/PlatformExt.js.kt`

**关键特性**：
- `openUrl()`：使用 `window.open(url, "_blank")`
- `shareText()`：使用 `window.alert()` 显示文本（因为 Web Share API 受限于 HTTPS）

---

## 数据库持久化系统

### 架构对比

| 平台 | ORM 框架 | 驱动 | 存储路径 | 持久化方式 |
|------|---------|------|---------|----------|
| **Android** | Room | BundledSQLiteDriver | `/data/data/{package}/databases/` | 应用沙盒 |
| **iOS** | Room | BundledSQLiteDriver | `~/my_app.db` | 用户主目录 |
| **JVM** | Room | BundledSQLiteDriver | `~/.local/share/my_app.db` | 用户主目录 |
| **Web** | SQLDelight | PersistedJsSqlDriver | localStorage | 浏览器存储 |

### Android 数据库初始化

**文件**：`composeApp/src/androidMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.android.kt`

```kotlin
actual fun getDatabase(): AppDatabase {
    // 1. 获取 Android Context（应用沙盒的入口）
    val context = requireNotNull(androidContext) { "androidContext is null" }
    
    // 2. 获取应用沙盒内的数据库文件路径
    //    位置：/data/data/{packageName}/databases/my_app.db
    val dbFile = context.getDatabasePath("my_app.db")
    
    // 3. 创建 Room 数据库
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = dbFile.absolutePath
    )
    .setDriver(BundledSQLiteDriver())  // 使用 Jetbrains 官方驱动
    .build()
}
```

**关键概念**：
- **BundledSQLiteDriver**：SQLite 库直接编译进 APK（不依赖系统 SQLite）
  - 优点：行为一致，不受 Android 版本影响
  - 跨平台兼容性更好
  
- **Context 和应用沙盒**：
  - 每个 App 有独立的沙盒目录
  - 卸载 App 时沙盒数据自动清理
  - 其他 App 无法访问

---

### iOS 数据库初始化

**文件**：`composeApp/src/iosMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.ios.kt`

```kotlin
actual fun getDatabase(): AppDatabase {
    // iOS 没有 Context 概念，直接用文件路径
    val dbFilePath = NSHomeDirectory() + "/my_app.db"
    
    // 使用 factory lambda 初始化数据库实例
    // 这是 iOS 特有的模式（Android 不需要 factory）
    return Room.databaseBuilder<AppDatabase>(
        name = dbFilePath,
        factory = { AppDatabaseCtor.initialize() }
    )
    .setDriver(BundledSQLiteDriver())
    .build()
}
```

**iOS 特有考虑**：
- `factory` 参数：iOS 平台的初始化方式
- `NSHomeDirectory()`：用户主目录（类似 `~`）
- 不需要显式处理沙盒（系统自动处理）

---

### JVM 数据库初始化

**文件**：`composeApp/src/jvmMain/kotlin/com/example/kmpcmp/room/DatabaseBuilder.jvm.kt`

```kotlin
actual fun getDatabase(): AppDatabase {
    // 1. 获取用户主目录
    val userHome = System.getProperty("user.home") ?: "."
    
    // 2. 数据库放在标准位置：~/.local/share/my_app.db
    val dbFile = Paths.get(userHome, ".local", "share", "my_app.db").toFile()
    
    // 3. 确保父目录存在
    dbFile.parentFile?.mkdirs()
    
    // 4. 创建数据库（API 与 iOS 类似）
    return Room.databaseBuilder<AppDatabase>(
        name = dbFile.absolutePath,
        factory = { AppDatabaseCtor.initialize() }
    )
    .setDriver(BundledSQLiteDriver())
    .build()
}
```

**JVM 特性**：
- 使用标准的 Linux XDG 路径约定
- `.local/share/` 目录存储应用数据
- 与大多数 Linux 应用保持一致

---

### Web (JS) 数据库实现 - 特殊设计

**文件**：`composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt`

#### 为什么需要自定义驱动？

sql.js（WASM 版 SQLite）的 `db.export()` 返回的 `Uint8Array` 与 WASM 线性内存共享。当 WASM 内存增长时，旧的 ArrayBuffer 被标记为 **detached**，Kotlin/JS 协程框架在恢复/GC 时可能触碰失效引用，导致 `CoroutinesInternalError`。

**解决方案**：
1. 完全绕过 `db.export()`
2. 将表数据序列化为字符串保存到 `localStorage`
3. 页面刷新时，创建新数据库 → 执行 Schema → 从 localStorage 恢复数据

#### 实现关键部分

```kotlin
// PersistedJsSqlDriver 的三个核心职责：

// 1️⃣ 保存用户数据到 localStorage（避免使用 db.export()）
fun saveUsers(users: List<Pair<String, Long>>) {
    // 序列化格式：name1:age1,name2:age2
    // 转义反斜杠、逗号、冒号，避免解析歧义
    val serialized = users.joinToString(",") { (name, age) ->
        val escaped = name
            .replace("\\", "\\\\")
            .replace(",", "\\,")
            .replace(":", "\\:")
        "$escaped:$age"
    }
    localStorage.setItem(DB_KEY, serialized)
}

// 2️⃣ 从 localStorage 读取用户数据
fun loadUsers(): List<Pair<String, Long>> {
    val saved = localStorage.getItem(DB_KEY) ?: return emptyList()
    // 找最后一个冒号分离 name 和 age
    // 反转移义：与 saveUsers 顺序相反
    return saved.split(",").mapNotNull { item ->
        val colonIdx = item.lastIndexOf(':')
        if (colonIdx <= 0) return@mapNotNull null
        
        val escapedName = item.substring(0, colonIdx)
        val name = escapedName
            .replace("\\:", ":")
            .replace("\\,", ",")
            .replace("\\\\", "\\")
        
        val age = item.substring(colonIdx + 1).toLongOrNull() ?: return@mapNotNull null
        name to age
    }
}

// 3️⃣ 创建新数据库时恢复旧数据
suspend fun create(schema: SqlSchema): PersistedJsSqlDriver {
    // 调用 initSqlJs() 创建新的内存数据库
    val sqlJs = initSqlJs.asDynamic()().unsafeCast<SqlJsStatic>()
    val ctor = sqlJs.asDynamic().Database
    val database: Database = js("new ctor()").unsafeCast<Database>()
    
    val driver = PersistedJsSqlDriver(database)
    schema.create(driver)  // 执行建表
    return driver
}
```

#### 使用流程

```kotlin
// 初始化
val driver = PersistedJsSqlDriver.create(WebDatabase.Schema)
val db = WebDatabase(driver)

// 恢复旧数据
val oldUsers = PersistedJsSqlDriver.loadUsers()
oldUsers.forEach { (name, age) ->
    db.userQueries.insertUser(name, age)
}

// 每次数据变更时保存
driver.saveUsers(db.userQueries.selectAll().executeAsList())
```

---

## 各平台实现对比

### 平台初始化入口

#### Android
```kotlin
// MainActivity.kt
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidContext = applicationContext  // 全局注入 Context
        enableEdgeToEdge()
        setContent { App() }
    }
}
```

#### iOS
```kotlin
// MainViewController.kt
fun MainViewController() = ComposeUIViewController { App() }
```

#### JVM
```kotlin
// main.kt
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "KmpCmp") {
        App()
    }
}
```

#### Web (JS)
```kotlin
// index.html 中加载 compiled JavaScript
// Compose 自动在 DOM 中初始化
```

---

### 平台信息获取

#### commonMain (expect)
```kotlin
interface Platform {
    val name: String
}
expect fun getPlatform(): Platform
```

#### 各平台实现 (actual)

**Android**：获取 SDK 版本
```kotlin
class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}
```

**iOS**：获取系统版本
```kotlin
class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}
```

**JVM**：获取 Java 版本
```kotlin
class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}
```

**JS**：标识为 Kotlin/JS
```kotlin
class JsPlatform: Platform {
    override val name: String = "Web with Kotlin/JS"
}
```

---

### UI 实现分布

#### commonMain
- `App.kt`：顶层容器，包含标题和 AppContent
- `Greeting.kt`：平台识别示例
- `AppContent.kt`：expect 函数，UI 内容由各平台实现
- `intent/IntentDemoScreen.kt`：导航演示屏幕

#### nonJsMain (Android/iOS/JVM 共用)
```kotlin
@Composable
actual fun AppContent() {
    RoomDemoScreen(database = getDatabase())
}
```

#### jsMain (Web 特有)
```kotlin
@Composable
actual fun AppContent() {
    // 异步初始化 PersistedJsSqlDriver
    // 恢复 localStorage 中的数据
    // 展示 SqlDelightDemoScreen
}
```

---

## 核心代码流程

### 流程 1：Intent 导航流程（以 openUrl 为例）

```
用户点击 "打开浏览器" 按钮
  ↓
IntentDemoScreen.kt (commonMain) 调用 openUrl(url)
  ↓
根据平台选择具体实现：
  ├─ Android: PlatformExt.android.kt
  │   └─ Intent.ACTION_VIEW → startActivity()
  ├─ iOS: PlatformExt.ios.kt
  │   └─ UIApplication.openURL()
  ├─ JVM: PlatformExt.jvm.kt
  │   └─ Desktop.getDesktop().browse()
  └─ Web: PlatformExt.js.kt
      └─ window.open(url, "_blank")
  ↓
系统打开浏览器显示页面
```

### 流程 2：数据库写入流程（Android/iOS/JVM）

```
用户输入姓名和年龄，点击 "添加用户"
  ↓
RoomDemoScreen (nonJsMain) 启动协程
  ↓
coroutineScope.launch {
    userDao.insert(User(name, age))  // suspend 函数
}
  ↓
在后台线程执行数据库操作
  ↓
Room DAO 插入数据到数据库文件
  ├─ Android: /data/data/{package}/databases/my_app.db
  ├─ iOS: ~/my_app.db
  └─ JVM: ~/.local/share/my_app.db
  ↓
Flow 发射新数据
  ↓
collectAsState() 转换为 State
  ↓
Compose 检测 State 变化，重新绘制列表
```

### 流程 3：Web 数据库持久化流程

```
页面初始化
  ↓
PersistedJsSqlDriver.create(schema)
  ├─ initSqlJs() → 创建 sql.js Database 实例
  ├─ schema.create(driver) → 执行建表
  └─ loadUsers() 从 localStorage 恢复旧数据
  ↓
用户添加新用户
  ↓
SqlDelightDemoScreen 启动协程
  ↓
userQueries.insertUser(name, age)
  ↓
driver.saveUsers(allUsers)
  ├─ 序列化用户列表
  └─ 保存到 localStorage["kmpcmp_users_data"]
  ↓
用户刷新页面
  ↓
重复初始化流程，自动恢复数据
```

---

## 设计总结

### expect/actual 机制的优势

| 方面 | 传统做法 | KMP expect/actual |
|------|--------|------------------|
| **代码共享** | 复制粘贴 | 一份代码多平台 |
| **平台特性** | 复杂的条件编译 | 清晰的 expect/actual 分离 |
| **维护成本** | 高（多处修改） | 低（共享逻辑） |
| **新增平台** | 重写全部代码 | 仅需实现 actual 函数 |

### 项目中的最佳实践

1. ✅ **统一接口，多样实现**
   - commonMain 定义 expect
   - 各平台实现 actual

2. ✅ **充分利用原生能力**
   - Android 用 Intent、Context
   - iOS 用 UIKit、NSHomeDirectory
   - JVM 用 Desktop API
   - JS 用 DOM API、localStorage

3. ✅ **优雅处理平台差异**
   - Android/iOS/JVM：共用 Room
   - Web：特殊设计 PersistedJsSqlDriver
   - 通过 nonJsMain 减少重复代码

4. ✅ **协程 + 响应式编程**
   - suspend 函数执行长操作
   - Flow + State 自动更新 UI
   - 避免阻塞主线程

---

## 扩展阅读

相关文件说明：
- [数据库实现细节](./web-database-persistence-implementation.md)
- [sql.js 协程问题](./sqljs-export-coroutine-crash-analysis.md)
- [数据库架构概览](./DATABASES_OVERVIEW.md)

