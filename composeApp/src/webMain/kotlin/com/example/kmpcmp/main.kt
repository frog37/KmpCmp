package com.example.kmpcmp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

// Web 端的程序入口文件。
// 作用：无论是编译成普通的 JS 还是 Wasm，只要是运行在浏览器页面中，都会从这个 main 函数启动。
// 关系：它是 Web 端特有的文件，负责使用 ComposeViewport 初始化一个 Web Canvas 画布，
// 并在画布中渲染我们在 commonMain 里写的跨平台视图 App()。
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // 将 Compose 视图挂载到网页的 HTML 元素上（默认挂载到 body 下生成的 canvas 元素上）
    ComposeViewport {
        App()
    }
}