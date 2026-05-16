package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Web/JS 平台的 HttpClient actual 实现。
 *
 * - engine 选择 Js：在浏览器里会走 fetch/XHR。
 * - 浏览器环境可能遇到 CORS：
 *   这不是 Ktor 的问题，而是浏览器的安全策略。
 *   本示例请求的 JsonPlaceholder 通常允许跨域访问，因此一般可直接跑通。
 */
actual fun createHttpClient(): HttpClient {
    return HttpClient(Js) {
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
