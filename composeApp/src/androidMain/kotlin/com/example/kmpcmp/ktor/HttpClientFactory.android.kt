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
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                }
            )
        }

        install(Logging) {
            level = LogLevel.INFO
        }
    }
}
