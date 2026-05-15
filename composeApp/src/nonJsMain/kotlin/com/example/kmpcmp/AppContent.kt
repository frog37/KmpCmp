package com.example.kmpcmp

import androidx.compose.runtime.Composable
import com.example.kmpcmp.room.RoomDemoScreen
import com.example.kmpcmp.room.getDatabase

/**
 * 非 Web 平台 (Android/iOS/JVM) 的 AppContent 实现。
 *
 * 【职责说明】
 * - 这是 AppContent.kt 中 的 expect 声明的 actual 实现
 * - nonJsMain 是一个特殊的源集配置：匆查 build.gradle.kts 中的 sourceSet 配置
 * - nonJsMain 会被 Android 、iOS 、JVM 平台同时编译，但不会帮包含在 JS 编译中
 *
 * 【演化示例】
 * 1. Android 编译流程：
 *    App() → AppContent() (expect)
 *    → nonJsMain/AppContent.kt (actual)
 *    → RoomDemoScreen(getDatabase())  [追踻.android.kt]
 *
 * 2. iOS 编译流程：
 *    App() → AppContent() (expect)
 *    → nonJsMain/AppContent.kt (actual)
 *    → RoomDemoScreen(getDatabase())  [追踻.ios.kt]
 *
 * 3. JVM 编译流程：
 *    App() → AppContent() (expect)
 *    → nonJsMain/AppContent.kt (actual)
 *    → RoomDemoScreen(getDatabase())  [追踻.jvm.kt]
 *
 * 【getDatabase() 的设计】
 * - getDatabase() 是一个 expect/actual 函数：
 *   - commonMain 中和敬 expect fun getDatabase(): AppDatabase
 *   - 每个平台提供 actual 实现（例如 DatabaseBuilder.android.kt ✔ actual fun getDatabase()）
 * - 这样每个平台都能提供是自己特定技澒的数据库实现：
 *   - Android：Room database 基于 SQLite
 *   - iOS：Room database 基于 SQLite
 *   - JVM：Room database 基于 SQLite
 *
 * 【Room + Navigation 的关系】
 * - 除了 AppContent 需要配置数据库之外，导航基本通过另有的文件管理
 *   (AppNavigation.kt 算是详见上文的导航架构)
 * - RoomDemoScreen 是一个演示屏幕，演示客户样本的 CRUD 操作
 */
@Composable
actual fun AppContent() {
    // [关键] 获取当前平台所对应的 Room 数据库实现
    // getDatabase() 是一个 expect/actual 函数，不同平台会调用对应的 actual 实现
    // - DatabaseBuilder.android.kt 提供 Android Room 数据库
    // - DatabaseBuilder.ios.kt 提供 iOS Room 数据库
    // - DatabaseBuilder.jvm.kt 提供 JVM Room 数据库
    RoomDemoScreen(database = getDatabase())
}
