package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Android 平台的 HttpClient actual 实现。
 *
 * - engine 选择 OkHttp：这是 Android 生态最常用/稳定的 HTTP 引擎。
 * - 插件安装（ContentNegotiation/Logging）保持和其他平台一致：
 *   这样“业务层”才能真正做到跨平台一致。
 */
actual fun createHttpClient(): HttpClient {
    return HttpClient(OkHttp) {
        // ContentNegotiation 插件：自动把响应体从 JSON 反序列化为 Kotlin 对象
        install(ContentNegotiation) {
            // 使用 kotlinx.serialization 进行 JSON 序列化/反序列化
            json(
                Json {
                    // 忽略 JSON 中未知字段，防止服务端新增字段导致解析报错
                    ignoreUnknownKeys = true
                }
            )
        }

        // Logging 插件：在 Logcat 输出每次请求的 URL、Header、Body 等信息，方便调试
        install(Logging) {
            // INFO 级别只输出摘要信息（URL、Method、Status），可选 ALL 输出完整 Body
            level = LogLevel.INFO
        }
    }
}
