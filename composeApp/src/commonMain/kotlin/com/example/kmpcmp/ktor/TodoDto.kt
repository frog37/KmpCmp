package com.example.kmpcmp.ktor

import kotlinx.serialization.Serializable

/**
 * JsonPlaceholder 的 `/todos/1` 响应数据模型。
 *
 * 你可以把它理解成「网络层的领域模型 / DTO (Data Transfer Object)」。
 *
 * ## 为什么放在 commonMain？
 * - 这是纯 Kotlin 数据类 + kotlinx.serialization 注解。
 * - 不依赖任何平台（Android/iOS/JVM/JS）API。
 * - 所以所有平台都可以共享同一份数据定义。
 *
 * ## 为什么要 @Serializable？
 * - Ktor 的 `ContentNegotiation + kotlinx.serialization` 会用它把 JSON 解析成 Kotlin 对象。
 * - 这比 Retrofit + Gson 更“多平台友好”，因为 kotlinx.serialization 是 KMP 生态的一等公民。
 */
@Serializable
data class TodoDto(
    val userId: Int,
    val id: Int,
    val title: String,
    val completed: Boolean,
)
