package com.example.kmpcmp

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

/**
 * 桌面端（JVM/Desktop）应用的入口函数。
 *
 * 职责说明：
 * - 这是 Kotlin/JVM + Compose Desktop 应用的启动点
 * - 创建一个操作系统原生的桌面窗口（Window），运行 KMP 跨平台 Compose 应用
 * - application {...} 是 Compose Desktop 提供的 DSL，用于创建和管理应用生命周期
 *
 * 导航架构说明：
 * - 桌面端的导航完全由 NavController（位于 AppNavigation.kt）管理
 * - 返回按钮、键盘快捷键等都会被 NavController 处理
 * - 与 Android/iOS 相比，桌面端提供了更多自定义窗口的选项（大小、位置、图标等）
 *
 * 参数说明：
 * - onCloseRequest = ::exitApplication：窗口关闭时调用 exitApplication()，优雅关闭应用
 * - title = "KmpCmp"：窗口标题栏显示的文本
 */
fun main() = application {
    // 创建一个桌面窗口容器
    Window(
        // [关键] 窗口关闭请求的处理：调用 exitApplication() 来关闭应用
        onCloseRequest = ::exitApplication,
        // [关键] 设置窗口的标题栏文本
        title = "KmpCmp",
    ) {
        // 在窗口内渲染 KMP 跨平台应用的根组件
        // App() 会创建主题、布局、导航结构，最后调用 AppContent()
        App()
    }
}