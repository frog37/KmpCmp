package com.example.kmpcmp

// 传统 JS 网页端（Kotlin/JS）的具体实现文件。
// 作用：提供平台名称为 "Web with Kotlin/JS"。这是 Kotlin 最初支持的 Web 方案，代码被直接翻译为 JavaScript 代码执行。
// 关系：和 Wasm 平台相同，它也是通过 actual 关键字具体实现了 commonMain里定义的 expect函数。
// 你的项目目前同时包含了 jsMain 和 wasmJsMain，这表示它的构建脚本可能配置了提供两种 Web 构建版本（传统JS和新架构Wasm）。
class JsPlatform: Platform {
    override val name: String = "Web with Kotlin/JS"
}

actual fun getPlatform(): Platform = JsPlatform()