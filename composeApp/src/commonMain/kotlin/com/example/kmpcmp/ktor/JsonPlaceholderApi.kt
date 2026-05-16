package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

/**
 * 一个非常薄的 API 封装：把「请求细节」从 UI 中剥离。
 *
 * 这样你可以把学习重点分成两块：
 * 1) Ktor Client 怎么配置（HttpClientFactory）
 * 2) 业务调用怎么写（这里）
 *
 * 在真实项目里，你通常会把 baseUrl、认证、错误处理等也集中在这一层。
 * 但为了学习，我们先做“最小可跑”。
 */
class JsonPlaceholderApi(
    private val client: HttpClient,
) {

    /**
     * 请求一个固定的示例接口：
     * https://jsonplaceholder.typicode.com/todos/1
     *
     * 重点：
     * - `get(url)` 发起 GET 请求
     * - `body<TodoDto>()` 会触发 ContentNegotiation，把响应 JSON 解析成 TodoDto
     */
    suspend fun fetchTodo1(): TodoDto {
        return client
            .get("https://jsonplaceholder.typicode.com/todos/1")
            .body()
    }
}
