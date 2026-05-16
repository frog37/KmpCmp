package com.example.kmpcmp

import kotlinx.serialization.Serializable

/**
 * 应用内所有导航路由的定义。
 *
 * 这是一个密封类（sealed class），用于定义类型安全的路由。
 * 在最新的 Navigation Compose 中，官方推荐使用类型安全路由（Type-Safe Routes）
 * 替代传统的字符串路由，以提高编译期检查和代码安全性。
 *
 * 【为什么使用密封类？】
 * 1. 编译器会检查 when 表达式的穷举性：如果新增了路由类型，编译器会强制要求处理新的分支
 * 2. 所有可能的路由都集中在一个文件中，便于维护和查阅
 * 3. 与 Kotlin 序列化配合，支持复杂参数的自动序列化/反序列化
 *
 * 【@Serializable 注解】
 * - kotlinx.serialization 提供的注解，用于标记可序列化的类
 * - Navigation Compose 内部使用 Kotlin 序列化来处理路由参数的序列化和反序列化
 * - 这样无需手动处理 Bundle 或 Intent，完全由框架自动管理
 *
 * 【参数传递原理】
 * 1. 从首页跳转到详情页时：navController.navigate(Screen.Detail(id = 123))
 * 2. Navigation 框架自动将 Screen.Detail 对象序列化
 * 3. 在详情页的 composable<Screen.Detail> { backStackEntry -> } 中
 * 4. 使用 toRoute<Screen.Detail>() 反序列化得到原始对象
 * 5. 取出其中的 id 参数供页面使用
 */
sealed class Screen {
    /**
     * 应用首页的路由标记。
     * 使用 data object 而非 data class 是因为首页不需要传递任何参数。
     *
     * 在 NavHost 中的 startDestination 设置为 Screen.Home，
     * 表示应用启动时默认显示首页。
     */
    @Serializable
    data object Home : Screen()

    @Serializable
    data object AppContent : Screen()

    @Serializable
    data object IntentDemo : Screen()

    /**
     * Ktor Client 示例页面的路由标记。
     *
     * 这个页面不需要参数，因此使用 data object。
     *
     * 使用示例：
     * - 跳转：navController.navigate(Screen.KtorTodo)
     */
    @Serializable
    data object KtorTodo : Screen()

    /**
     * 详情页的路由标记，接收一个整数参数 id。
     *
     * 参数说明：
     * @param id 用户ID或其他唯一标识，从首页跳转时传递过来
     *
     * 使用示例：
     * - 跳转：navController.navigate(Screen.Detail(id = 10086))
     * - 接收：val detail = backStackEntry.toRoute<Screen.Detail>()
     *         val id = detail.id  // 得到 10086
     */
    @Serializable
    data class Detail(val id: Int) : Screen()

    @Serializable
    data object Coroutine : Screen()
}

