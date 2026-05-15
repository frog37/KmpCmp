package com.example.kmpcmp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.kmpcmp.coroutines.CoroutineDemoScreen

/**
 * 应用的根组件。
 *
 * 【职责说明】
 * 这个函数是整个 KMP Compose 应用的最顶层入口，负责：
 * 1. 初始化全局样式和主题（MaterialTheme）
 * 2. 创建根布局结构（Surface + Column）
 * 3. 显示应用的问候语/标题
 * 4. 调用平台特定的内容组件 AppContent()
 *
 * 【跨平台调用链】
 * 1. Android:
 *    MainActivity.onCreate()
 *    → setContent { App() }
 *    → App() 显示 TabRow，用户选择“数据库演示”或“协程演示”
 *    → 选择“数据库演示”时调用 AppContent()
 *    → nonJsMain/AppContent.kt 的 actual 实现 → RoomDemoScreen
 *
 * 2. iOS:
 *    MainViewController()
 *    → ComposeUIViewController { App() }
 *    → App() 显示 TabRow，用户选择“数据库演示”或“协程演示”
 *    → 选择“数据库演示”时调用 AppContent()
 *    → nonJsMain/AppContent.kt 的 actual 实现 → RoomDemoScreen
 *
 * 3. JVM/Desktop:
 *    main()
 *    → application { Window { App() } }
 *    → App() 显示 TabRow，用户选择“数据库演示”或“协程演示”
 *    → 选择“数据库演示”时调用 AppContent()
 *    → nonJsMain/AppContent.kt 的 actual 实现 → RoomDemoScreen
 *
 * 4. Web/JS:
 *    main()
 *    → ComposeViewport { App() }
 *    → App() 显示 TabRow，用户选择“数据库演示”或“协程演示”
 *    → 选择“数据库演示”时调用 AppContent()
 *    → jsMain/AppContent.js.kt 的 actual 实现 → SqlDelightDemoScreen
 *
 * 【MaterialTheme 的作用】
 * - 提供全应用的统一视觉风格（颜色、排版、形状）
 * - 所有子组件中的 MaterialTheme.colorScheme 等调用都会使用这里定义的主题
 * - 自动适配深色/浅色模式
 *
 * 【Surface 的作用】
 * - Material Design 的背景容器
 * - 提供统一的背景色，可响应主题变化
 * - modifier = Modifier.fillMaxSize() 使其铺满整个屏幕
 *
 * 【AppContent() 的调用】
 * - 这是一个 expect/actual 函数（Kotlin Multiplatform 的多态机制）
 * - App.kt 中声明 expect fun AppContent()
 * - 每个平台分别实现：
 *   • nonJsMain/AppContent.kt 中的 actual fun AppContent()
 *   • jsMain/AppContent.js.kt 中的 actual fun AppContent()
 * - 这样可以在不修改 App.kt 的情况下，为不同平台提供不同的实现
 */
@Composable
fun App() {
    // 获取跨平台的问候信息
    val greeting = Greeting().greet()

    // 应用全局主题设置
    MaterialTheme {
        // 根背景容器，填满整个屏幕
        Surface(modifier = Modifier.fillMaxSize()) {
            // 竖直布局容器
            Column(modifier = Modifier.fillMaxSize()) {
                // 【第一部分】显示应用标题和问候信息
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,  // 使用大标题样式
                    modifier = Modifier
                        .fillMaxWidth()  // 填满整个宽度
                        .padding(horizontal = 24.dp, vertical = 20.dp)  // 周边内边距
                )

                // 【第二部分】分隔符
                Spacer(modifier = Modifier.height(8.dp))

                // 【第三部分】顶部标签页，用于切换不同演示模块
                // TabRow 是 Material3 的标签导航组件，selectedTabIndex 控制当前选中的标签
                var selectedTab by remember { mutableStateOf(0) }
                val tabs = listOf("数据库演示", "协程演示")
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }

                // 【第四部分】根据选中的标签显示对应内容
                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> {
                            // AppContent() 会根据编译的目标平台执行对应的 actual 实现：
                            // - 非 JS 平台：显示 RoomDemoScreen（数据库演示）
                            // - JS 平台：显示 SqlDelightDemoScreen（持久化数据库演示）
                            AppContent()
                        }
                        1 -> {
                            // 显示协程交互式演示页面
                            // CoroutineDemoScreen 完全用 commonMain 代码编写，在所有平台通用
                            CoroutineDemoScreen()
                        }
                    }
                }
            }
        }
    }
}
