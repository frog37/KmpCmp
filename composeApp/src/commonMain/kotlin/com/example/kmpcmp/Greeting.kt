package com.example.kmpcmp

// 跨平台的业务逻辑类示例
class Greeting {
    // 获取当前正在运行的平台信息（这个函数使用 expect/actual 在每个平台分别实现）
    private val platform = getPlatform()

    // 暴露的公共方法，返回一个问候语
    fun greet(): String {
        return "Hello, ${platform.name}!"
    }
}