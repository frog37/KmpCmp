package com.example.kmpcmp

// Wasm (WebAssembly) 平台的具体实现文件。
// 作用：提供平台名称为 "Web with Kotlin/Wasm"，它利用了更新更快的 WebAssembly 技术在浏览器中运行。
// 关系：KMP 支持将项目编译到多种平台。这里使用 actual 关键字，实现了在 commonMain 里声明的 expect 函数 getPlatform()。
// 当编译器把代码打包给基于 Wasm 的 Web 平台时，将会自动使用这个文件里的实际实现。
class WasmPlatform: Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()