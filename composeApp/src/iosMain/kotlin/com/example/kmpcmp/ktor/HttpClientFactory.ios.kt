package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * iOS 平台的 HttpClient actual 实现。
 *
 * - engine 选择 Darwin：底层是 iOS 的 NSURLSession。
 * - 注意：你写在 commonMain 的 UI/业务层并不知道“Darwin”存在，
 *   它只调用 `createHttpClient()`，这就是 expect/actual 的意义。
 */
actual fun createHttpClient(): HttpClient {
    return HttpClient(Darwin) {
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
