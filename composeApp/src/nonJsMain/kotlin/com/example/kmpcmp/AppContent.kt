package com.example.kmpcmp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun AppContent(onPopBackStack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DataBase 示例") },
                navigationIcon = {
                    Button(onClick = onPopBackStack) {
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
            verticalArrangement = Arrangement.Top,
        ) {
            RoomDemoScreen(database = getDatabase())
        }
    }
}
