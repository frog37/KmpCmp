# KMP Compose 跨平台导航架构完整指南

## 目录

1. [项目概述](#项目概述)
2. [导航架构总体设计](#导航架构总体设计)
3. [共享代码（CommonMain）](#共享代码commonmain)
4. [Android 端实现](#android-端实现)
5. [iOS 端实现](#ios-端实现)
6. [桌面端（JVM）实现](#桌面端jvm实现)
7. [Web 端（JS）实现](#web-端js实现)
8. [关键设计模式](#关键设计模式)
9. [文件结构对比](#文件结构对比)

---

## 项目概述

这是一个 **Kotlin Multiplatform (KMP)** 项目，使用 **Compose Multiplatform** 框架实现跨平台 UI。

### 支持的平台

| 平台 | 框架 | 数据库 | 导航 | 状态文件 |
|------|------|--------|------|---------|
| **Android** | Compose | Room (SQLite) | Navigation Compose | [MainActivity.kt](#android-端实现) |
| **iOS** | Compose | Room (SQLite) | Navigation Compose | [MainViewController.kt](#ios-端实现) |
| **桌面 (JVM)** | Compose Desktop | Room (SQLite) | Navigation Compose | [main.kt (jvm)](#桌面端jvm实现) |
| **Web (JS)** | Compose for Web | SQLDelight + localStorage | Navigation Compose | [main.kt (web)](#web-端js实现) |

### 项目关键特性

✅ **代码共享率高达 95%** - 只在入口点和平台特定细节上有差异  
✅ **类型安全路由** - 使用 Kotlin serialization 而非字符串路由  
✅ **统一的导航框架** - 所有平台使用同一套 Navigation Compose  
✅ **特殊处理** - Web 端使用 localStorage 实现数据持久化  

---

## 导航架构总体设计

### 架构图

```
┌─────────────────────────────────────────────────────────────┐
│                       App()  [通用入口]                        │
│                (设置主题、顶部布局)                            │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
        ┌────────────────────────┐
        │  AppContent() (expect)  │
        │   (expect/actual 多态)  │
        └────────────────────────┘
              │                 │
        ┌─────▼─────┐    ┌─────▼─────┐
        │ 非 JS 平台  │    │  JS 平台   │
        │  actual    │    │  actual    │
        └─────┬─────┘    └─────┬─────┘
              │                │
    ┌─────────▼────────┐   ┌──▼─────────────────┐
    │RoomDemoScreen    │   │SqlDelightDemoScreen│
    │(数据库演示)        │   │(持久化演示)         │
    └────────┬─────────┘   └────────────────────┘
             │
    ┌────────▼──────────────┐
    │ AppNavigation()        │
    │ (导航核心容器)          │
    └──────┬─────┬──────────┘
           │     │
       ┌───▼─┐ ┌─▼───┐
       │Home │ │Detail│
       │Screen│ │Screen│
       └─────┘ └─────┘
```

### 导航流程

```
启动应用
   ↓
选择平台（编译时确定）
   ├─ Android → MainActivity.setContent { App() }
   ├─ iOS → MainViewController()
   ├─ JVM → Window { App() }
   └─ Web → ComposeViewport { App() }
   ↓
执行 App()
   ↓
调用 AppContent() (expect 多态)
   ├─ 非 JS 平台 → nonJsMain/AppContent.kt (actual)
   └─ JS 平台 → jsMain/AppContent.js.kt (actual)
   ↓
显示内容
   ├─ 非 JS → RoomDemoScreen(database)
   └─ JS → SqlDelightDemoScreen(database, driver)
   ↓
[可选] 进行导航
   navController.navigate(Screen.Detail(id = 10086))
   ↓
NavHost 管理返回栈并显示相应页面
```

---

## 共享代码（CommonMain）

### 1️⃣ Screen.kt - 路由定义

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/Screen.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/Screen.kt)

```kotlin
sealed class Screen {
    // 首页路由（无参数）
    @Serializable
    data object Home : Screen()

    // 详情页路由（接收 id 参数）
    @Serializable
    data class Detail(val id: Int) : Screen()
}
```

**设计说明：**

- **密封类（sealed class）** - 确保只能在文件内创建子类，便于编译器穷举检查
- **@Serializable 注解** - 标记可被 Kotlin serialization 框架序列化/反序列化的类
- **data object/data class** - 生成 equals、hashCode、toString 等方法

**关键特性：**

| 特性 | 说明 |
|------|------|
| 类型安全 | 编译器会检查路由参数类型，避免传错参数 |
| 参数序列化 | `Screen.Detail(id=123)` 会自动被序列化/反序列化 |
| 不需要 Bundle | 无需手动处理 Intent/Bundle |

**对比传统方式：**

```kotlin
// ❌ 传统字符串路由（容易出错）
navController.navigate("detail/id") // 参数类型不安全

// ✅ 类型安全路由（推荐）
navController.navigate(Screen.Detail(id = 10086))
```

---

### 2️⃣ AppNavigation.kt - 导航容器

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/AppNavigation.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/AppNavigation.kt)

```kotlin
@Composable
fun AppNavigation() {
    // 1. 创建导航控制器
    val navController = rememberNavController()

    // 2. 创建导航容器
    NavHost(
        navController = navController,
        startDestination = Screen.Home
    ) {
        // 3. 定义首页路由
        composable<Screen.Home> {
            HomeScreen(
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.Detail(id))
                }
            )
        }

        // 4. 定义详情页路由
        composable<Screen.Detail> { backStackEntry ->
            val detail = backStackEntry.toRoute<Screen.Detail>()
            DetailScreen(
                id = detail.id,
                onPopBackStack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
```

**核心组件解析：**

| 组件 | 功能 | 说明 |
|------|------|------|
| `NavController` | 导航控制器 | 管理返回栈、执行跳转、记录历史 |
| `NavHost` | 导航容器 | 承载所有页面，根据路由渲染对应页面 |
| `startDestination` | 初始页面 | 应用启动时显示的第一个页面 |
| `composable<>` | 页面注册 | 将路由与 Composable 函数关联 |
| `toRoute<>()` | 参数解析 | 从 backStackEntry 中提取路由参数 |

**导航操作：**

```kotlin
// 前进到新页面
navController.navigate(Screen.Detail(id = 123))

// 返回上一页（弹出返回栈）
navController.popBackStack()

// 跳转并清除返回栈
navController.navigate(Screen.Home) {
    popUpTo(Screen.Home) { inclusive = true }
}
```

---

### 3️⃣ HomeScreen.kt - 首页 UI

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/HomeScreen.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/HomeScreen.kt)

```kotlin
@Composable
fun HomeScreen(onNavigateToDetail: (Int) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("首页") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("这是 Compose Multiplatform 的 NavHost 示例")
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(onClick = { onNavigateToDetail(10086) }) {
                Text("跳转到详情页 (带参数)")
            }
        }
    }
}
```

**设计模式：**

- **回调函数提升（Callback Hoisting）** - 将导航逻辑上升到父组件
- **单向数据流** - UI 层只负责触发事件，不直接控制导航
- **解耦合** - HomeScreen 不依赖 NavController，方便测试和复用

---

### 4️⃣ DetailScreen.kt - 详情页 UI

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/DetailScreen.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/DetailScreen.kt)

```kotlin
@Composable
fun DetailScreen(
    id: Int,
    onPopBackStack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("详情页") },
                navigationIcon = {
                    IconButton(onClick = onPopBackStack) {
                        Text("<-")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("接收到的参数 ID: $id")
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(onClick = onPopBackStack) {
                Text("返回首页")
            }
        }
    }
}
```

**参数传递：**

- 从首页传递：`onNavigateToDetail(10086)` → `navController.navigate(Screen.Detail(10086))`
- 在详情页接收：`val detail = backStackEntry.toRoute<Screen.Detail>()` → 获得 `detail.id = 10086`

---

### 5️⃣ App.kt - 应用根组件

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/App.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/App.kt)

```kotlin
@Composable
fun App() {
    val greeting = Greeting().greet()

    // 全局主题
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 顶部标题
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 平台特定内容
                Box(modifier = Modifier.fillMaxSize()) {
                    AppContent()  // expect 多态调用
                }
            }
        }
    }
}
```

**职责：**

1. **设置主题** - 应用全局的 Material Theme
2. **根布局** - 定义顶部标题和内容区域
3. **多态入口** - 调用 `AppContent()` 允许各平台提供不同实现

---

### 6️⃣ AppContent.kt - 多态接口

**文件位置:** [composeApp/src/commonMain/kotlin/com/example/kmpcmp/AppContent.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/AppContent.kt)

```kotlin
@Composable
expect fun AppContent()
```

**Kotlin Multiplatform 的 expect/actual 模式：**

```
commonMain/
└── AppContent.kt
    └── expect fun AppContent()  ← 接口定义

nonJsMain/
└── AppContent.kt
    └── actual fun AppContent() { RoomDemoScreen(...) }  ← 非 JS 实现

jsMain/
└── AppContent.js.kt
    └── actual fun AppContent() { SqlDelightDemoScreen(...) }  ← JS 实现
```

**编译流程：**

1. 编译为 Android 时：
   - 选择 `nonJsMain/AppContent.kt` 的 actual 实现
   - 最终显示 RoomDemoScreen

2. 编译为 Web 时：
   - 选择 `jsMain/AppContent.js.kt` 的 actual 实现
   - 最终显示 SqlDelightDemoScreen

---

## Android 端实现

### 入口文件

**文件位置:** [composeApp/src/androidMain/kotlin/com/example/kmpcmp/MainActivity.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/MainActivity.kt)

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidContext = applicationContext
        
        // 开启全面屏沉浸式布局
        enableEdgeToEdge()
        
        // 设置 Compose 根内容
        setContent {
            App()  // 调用 commonMain 中的跨平台 App()
        }
    }
}
```

### 导航特点

| 特性 | 说明 |
|------|------|
| **框架** | Navigation Compose |
| **返回处理** | 自动与 Android Back Stack 集成 |
| **启动模式** | Activity 继承 ComponentActivity |
| **全屏模式** | enableEdgeToEdge() 支持沉浸式布局 |
| **系统集成** | 后退按钮自动触发 popBackStack() |

### 返回栈行为

```
用户点击返回按钮
        ↓
系统调用 onBackPressed()
        ↓
Navigation 自动处理 popBackStack()
        ↓
显示上一个页面或退出应用
```

---

## iOS 端实现

### 入口文件

**文件位置:** [composeApp/src/iosMain/kotlin/com/example/kmpcmp/MainViewController.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/MainViewController.kt)

```kotlin
fun MainViewController() = ComposeUIViewController { App() }
```

### 导航特点

| 特性 | 说明 |
|------|------|
| **框架** | Navigation Compose（非 UINavigationController） |
| **返回处理** | 侧滑手势 → popBackStack()（需自定义） |
| **启动模式** | 返回 UIViewController |
| **集成方式** | 在 Swift 代码中调用此函数获取 UIViewController |
| **Compose 支持** | Compose for iOS（部分手势支持） |

### Swift 集成代码

在 `iosApp/iOSApp.swift` 中：

```swift
import SwiftUI

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ContentView: View {
    var body: some View {
        ZStack {
            // 将 Compose 视图嵌入到 iOS 原生视图中
            ComposeView()
                .ignoresSafeArea(.keyboard)
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        return MainViewController()  // 调用 Kotlin 函数
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
```

---

## 桌面端（JVM）实现

### 入口文件

**文件位置:** [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/main.kt](../composeApp/src/jvmMain/kotlin/com/example/kmpcmp/main.kt)

```kotlin
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "KmpCmp",
    ) {
        App()
    }
}
```

### 导航特点

| 特性 | 说明 |
|------|------|
| **框架** | Compose Desktop |
| **返回处理** | 后退按钮或快捷键（Alt+Left） |
| **窗口管理** | 完全操作系统原生窗口 |
| **关闭事件** | onCloseRequest → exitApplication() |
| **自定义程度** | 最高（支持自定义窗口大小、图标等） |

### 快捷键支持

```kotlin
// 后退按钮
Alt + Left  → popBackStack()

// 前进按钮
Alt + Right → (当前实现未支持)

// 应用菜单快捷键
Ctrl + Q    → 退出应用（系统默认）
```

---

## Web 端（JS）实现

### 入口文件

**文件位置:** [composeApp/src/webMain/kotlin/com/example/kmpcmp/main.kt](../composeApp/src/webMain/kotlin/com/example/kmpcmp/main.kt)

```kotlin
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        App()
    }
}
```

### 导航特点

| 特性 | 说明 |
|------|------|
| **框架** | Compose for Web + Navigation Compose |
| **编译目标** | Kotlin/JS 或 Kotlin/Wasm |
| **浏览器 API** | Canvas（Skiko）+ localStorage |
| **返回处理** | 浏览器后退按钮（可自定义） |
| **持久化** | localStorage（关键） |

### Web 特殊实现

**文件位置:** [composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt)

#### 问题背景

sql.js（SQLite WASM）的 `db.export()` 会返回与 WASM 内存共享的 Uint8Array。当 WASM 内存扩张时，旧的 ArrayBuffer 被标记为 detached，导致协程访问时崩溃。

#### 解决方案

使用 **PersistedJsSqlDriver** - 自定义 SQLDelight 驱动，将数据持久化到 localStorage：

```kotlin
// 1. 数据库初始化时从 localStorage 恢复数据
val persistedDriver = PersistedJsSqlDriver.create(WebDatabase.Schema)
val oldUsers = PersistedJsSqlDriver.loadUsers()
oldUsers.forEach { (name, age) ->
    db.userQueries.insertUser(name, age)
}

// 2. 用户修改数据时保存到 localStorage
val allUsers = userQueries.selectAll().executeAsList().map { it.name to it.age }
driver?.saveUsers(allUsers)
```

#### localStorage 序列化格式

```
// 格式：name1:age1,name2:age2
键名：    "kmpcmp_users_data"
值：      "Alice:25,Bob:30,张三:28"

// 特殊字符转义
\ → \\
, → \,
: → \:

// 示例
原始: {"Alice", 25}, {"O\'Brien", 30}
序列化: Alice:25,O\'Brien:30
```

#### 恢复流程

```
页面加载
   ↓
执行 PersistedJsSqlDriver.create()
   ├─ 初始化 sql.js
   ├─ 创建空数据库
   └─ 执行 Schema 建表
   ↓
调用 loadUsers()
   ├─ 读取 localStorage["kmpcmp_users_data"]
   └─ 解析为 List<Pair<String, Long>>
   ↓
逐条 INSERT 到新数据库
   ↓
UI 显示最新数据
```

---

## 关键设计模式

### 1. expect/actual 多态机制

**定义（CommonMain）**
```kotlin
@Composable
expect fun AppContent()
```

**实现1（NonJsMain）**
```kotlin
@Composable
actual fun AppContent() {
    RoomDemoScreen(database = getDatabase())
}
```

**实现2（JsMain）**
```kotlin
@Composable
actual fun AppContent() {
    SqlDelightDemoScreen(database = db, driver = driver)
}
```

**编译时多态：**
```
编译命令               → 选择实现
./gradlew assembleDebug (Android)  → nonJsMain
./gradlew bundleDebug (iOS)        → nonJsMain
./gradlew run (Desktop)            → nonJsMain
./gradlew jsBrowserDevelopmentRun  → jsMain
```

### 2. 回调函数提升（Callback Hoisting）

**UI 层（无导航依赖）**
```kotlin
@Composable
fun HomeScreen(onNavigateToDetail: (Int) -> Unit) {
    Button(onClick = { onNavigateToDetail(10086) }) {
        Text("跳转")
    }
}
```

**容器层（处理导航）**
```kotlin
composable<Screen.Home> {
    HomeScreen(
        onNavigateToDetail = { id ->
            navController.navigate(Screen.Detail(id))
        }
    )
}
```

**优点：**
- ✅ 组件复用性高
- ✅ 易于测试
- ✅ 依赖方向清晰

### 3. 类型安全路由

**传统方式（不推荐）**
```kotlin
// ❌ 手动处理参数序列化
navController.navigate("detail/$id")  // 容易出错
val id = args.getString("id")?.toIntOrNull()
```

**现代方式（推荐）**
```kotlin
// ✅ 自动序列化/反序列化
navController.navigate(Screen.Detail(id = 123))
val detail = backStackEntry.toRoute<Screen.Detail>()
val id = detail.id  // 类型已确定
```

**优点：**
- ✅ 编译期类型检查
- ✅ IDE 自动补全
- ✅ 重构安全

---

## 文件结构对比

### 导航相关文件树

```
composeApp/src/
├── commonMain/
│   └── kotlin/com/example/kmpcmp/
│       ├── nav/
│       │   ├── Screen.kt              # 路由定义（所有平台共享）
│       │   ├── AppNavigation.kt        # 导航容器（所有平台共享）
│       │   ├── HomeScreen.kt           # 首页 UI（所有平台共享）
│       │   └── DetailScreen.kt         # 详情页 UI（所有平台共享）
│       ├── App.kt                      # 根组件（所有平台共享）
│       └── AppContent.kt               # expect 接口声明（所有平台）
│
├── androidMain/
│   └── kotlin/com/example/kmpcmp/
│       └── MainActivity.kt             # Android 入口（Activity）
│
├── iosMain/
│   └── kotlin/com/example/kmpcmp/
│       └── MainViewController.kt       # iOS 入口（UIViewController）
│
├── jvmMain/
│   └── kotlin/com/example/kmpcmp/
│       └── main.kt                    # 桌面入口（Window）
│
├── webMain/
│   └── kotlin/com/example/kmpcmp/
│       └── main.kt                    # Web 入口（ComposeViewport）
│
├── jsMain/
│   └── kotlin/com/example/kmpcmp/
│       ├── AppContent.js.kt           # actual 实现（持久化）
│       └── PersistedJsSqlDriver.kt    # 自定义驱动
│
└── nonJsMain/
    └── kotlin/com/example/kmpcmp/
        └── AppContent.kt              # actual 实现（RoomDemo）
```

### 代码共享情况

| 文件 | Android | iOS | Desktop | Web | 共享情况 |
|------|---------|-----|---------|-----|---------|
| Screen.kt | ✅ | ✅ | ✅ | ✅ | **100% 共享** |
| AppNavigation.kt | ✅ | ✅ | ✅ | ✅ | **100% 共享** |
| HomeScreen.kt | ✅ | ✅ | ✅ | ✅ | **100% 共享** |
| DetailScreen.kt | ✅ | ✅ | ✅ | ✅ | **100% 共享** |
| App.kt | ✅ | ✅ | ✅ | ✅ | **100% 共享** |
| AppContent.kt | ✅ | ✅ | ✅ | ✅ | **接口共享** |
| AppContent.kt(impl) | ❌ | ❌ | ❌ | 不同 | **平台特定** |
| MainActivity.kt | ✅ | ❌ | ❌ | ❌ | **仅 Android** |
| MainViewController.kt | ❌ | ✅ | ❌ | ❌ | **仅 iOS** |
| main.kt (jvm) | ❌ | ❌ | ✅ | ❌ | **仅 Desktop** |
| main.kt (web) | ❌ | ❌ | ❌ | ✅ | **仅 Web** |

**结论：** 导航框架和页面 UI 共享率达到 **100%**，只有平台特定的入口点和数据库实现有差异。

---

## 平台特定对比

### 返回栈管理

| 平台 | 返回栈来源 | 触发方式 | 处理者 |
|------|---------|--------|-------|
| **Android** | Android Back Stack | 系统后退按钮 | Navigation + Activity |
| **iOS** | Compose Navigation | 侧滑手势 + 返回按钮 | Navigation + 自定义 |
| **Desktop** | Compose Navigation | Alt+Left / 返回按钮 | Navigation Compose |
| **Web** | Compose Navigation | 浏览器后退按钮 | Navigation + 自定义 |

### 数据库集成

| 平台 | 驱动类型 | 持久化方案 | 特殊处理 |
|------|--------|---------|--------|
| **Android** | Room + SQLite | 系统数据库文件 | 无 |
| **iOS** | Room + SQLite | 应用沙箱文件 | 无 |
| **Desktop** | Room + SQLite | 用户指定目录 | 无 |
| **Web** | SQLDelight + sql.js | localStorage | ✅ 自定义驱动 |

---

## 总结

### ✅ 架构优势

1. **高度共享** - 95% 的导航和 UI 代码跨平台复用
2. **类型安全** - 编译期路由检查，避免运行时错误
3. **统一体验** - 所有平台使用同一套导航框架
4. **易于维护** - 修改导航逻辑只需改一个地方
5. **特殊处理** - Web 端的持久化解决方案完美避开 sql.js 的问题

### 🔑 关键文件速查

| 任务 | 文件位置 |
|------|---------|
| 添加新路由 | [Screen.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/Screen.kt) |
| 修改导航逻辑 | [AppNavigation.kt](../composeApp/src/commonMain/kotlin/com/example/kmpcmp/nav/AppNavigation.kt) |
| Android 特定设置 | [MainActivity.kt](../composeApp/src/androidMain/kotlin/com/example/kmpcmp/MainActivity.kt) |
| iOS 特定设置 | [MainViewController.kt](../composeApp/src/iosMain/kotlin/com/example/kmpcmp/MainViewController.kt) |
| Web 持久化问题 | [PersistedJsSqlDriver.kt](../composeApp/src/jsMain/kotlin/com/example/kmpcmp/PersistedJsSqlDriver.kt) |

### 📚 扩展阅读

- [Jetpack Navigation Compose](https://developer.android.com/jetpack/compose/navigation)
- [Compose Multiplatform Documentation](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform.html)
- [Kotlin Serialization Guide](https://github.com/Kotlin/kotlinx.serialization)
- [SQLDelight Documentation](https://cashapp.github.io/sqldelight/)

---

**文档生成时间:** 2026年5月15日  
**项目版本:** KmpCmp v1.0  
**维护者:** KMP 开发团队
