package com.example.kmpcmp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

/**
 * Web 端（浏览器 JS/Wasm）应用的入口函数。
 *
 * 职责说明：
 * - 这是 Kotlin/JS 或 Kotlin/Wasm 编译后在浏览器中运行的启动点
 * - 无论编译目标是 JavaScript 还是 WebAssembly，都会从这个 main() 函数开始执行
 * - 使用 ComposeViewport DSL 将 Compose 应用挂载到网页中
 *
 * 导航架构说明：
 * - 浏览器端的导航由 NavController（位于 AppNavigation.kt）完全管理
 * - 但 Web 端有额外的持久化需求：使用 localStorage 保存应用状态
 * - 页面刷新时，AppContent.js.kt 会从 localStorage 恢复数据，确保用户数据不丢失
 * - 浏览器的前进/后退按钮可以通过自定义处理与 NavController 集成（当前实现未涉及）
 *
 * ComposeViewport 的工作原理：
 * - ComposeViewport 是 Compose Multiplatform 为 Web 平台提供的 DSL
 * - 它会自动创建一个 HTML canvas 元素并初始化 Skiko（图形库）
 * - Compose 的所有 UI 组件都会在 canvas 上绘制
 * - 事件（点击、输入等）会被捕获并转发到 Compose 事件系统
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // [关键] 使用 ComposeViewport 初始化 Web 应用
    // ComposeViewport 是 Compose for Web 的标准集成方式，负责：
    // 1. 创建 HTML canvas 元素
    // 2. 初始化渲染引擎和事件循环
    // 3. 将 Compose lambda 内的 UI 组件树绘制到 canvas 上
    ComposeViewport {
        // 调用 KMP 跨平台应用的根组件
        // App() 会设置主题、根布局，最后调用 AppContent()
        // 对于 Web 端，AppContent() 会执行 AppContent.js.kt 中的 actual 实现
        App()
    }
}