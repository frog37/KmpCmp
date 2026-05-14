package com.example.kmpcmp.nav

import kotlinx.serialization.Serializable

/**
 * 这是一个路由定义的密封类，用于管理所有页面的路由地址
 * 在 最新的 KMP Navigation Compose 中，官方推荐使用类型安全 (Type-Safe) 路由。
 */
sealed class Screen {
    // 首页的路由对象
    @Serializable
    data object Home : Screen()

    // 详情页的路由对象，接收参数 id
    @Serializable
    data class Detail(val id: Int) : Screen()
}
