package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Desktop/JVM 平台的 HttpClient actual 实现。
 *
 * - engine 选择 CIO：Ktor 自带的 JVM 引擎，跨平台概念更“纯粹”。
 *   （你也可以选 OkHttp engine，但那会把 OkHttp 依赖带到 Desktop。）
 */
actual fun createHttpClient(): HttpClient {
    return HttpClient(CIO) {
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
