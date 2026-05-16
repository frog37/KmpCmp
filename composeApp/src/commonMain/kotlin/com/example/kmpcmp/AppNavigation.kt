package com.example.kmpcmp.nav

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.kmpcmp.AppContent
import com.example.kmpcmp.Screen
import com.example.kmpcmp.coroutines.CoroutineDemoScreen
import com.example.kmpcmp.intent.IntentDemoScreen
import com.example.kmpcmp.ktor.KtorTodoScreen
import com.example.kmpcmp.nav.DetailScreen
import com.example.kmpcmp.nav.HomeScreen

/**
 * 整个应用程序的导航入口。
 * 这里定义了所有的页面和它们之间的跳转逻辑。
 */
@Composable
fun AppNavigation() {
    // 1. 创建 NavController：它是整个导航系统的核心组件，用于记录返回栈（Back Stack）以及控制页面的跳转
    val navController = rememberNavController()

    // 2. 创建 NavHost：用于承载所有的导航页面(Composable)
    // startDestination 指定了应用的初始页面（这里是 Home 对象）
    NavHost(
        navController = navController,
        startDestination = Screen.Home
    ) {

        // 3. 定义 "Home" 页面的路由和对应的 Composable 视图
        composable<Screen.Home> {
            HomeScreen(
                onNavigateToDetail = { id ->
                    // 当需要前往 Detail 页时，直接传递对象
                    navController.navigate(Screen.Detail(id))
                },
                onNavigateToCoroutine = {
                    navController.navigate(Screen.Coroutine)
                },
                onNavigateToKtorTodo = {
                    navController.navigate(Screen.KtorTodo)
                },
                onNavigateToAppContent = {
                    navController.navigate(Screen.AppContent)
                },
                onNavigateToIntentDemo = {
                    navController.navigate(Screen.IntentDemo)
                },
            )
        }

        // 4. 定义 "Detail" 页面的路由
        // Navigation 内部已通过 Serialization 实现自动解析
        composable<Screen.Detail> { backStackEntry ->
            // 从 backStackEntry 使用 toRoute 方法提取传递过来的真实对象
            val detail = backStackEntry.toRoute<Screen.Detail>()

            DetailScreen(
                id = detail.id,
                onPopBackStack = {
                    // 出栈返回上一个页面
                    navController.popBackStack()
                }
            )
        }

        composable<Screen.Coroutine> {
            CoroutineDemoScreen(
                onPopBackStack = {
                    navController.popBackStack()
                }
            )
        }

        composable<Screen.KtorTodo> {
            KtorTodoScreen(
                onPopBackStack = {
                    navController.popBackStack()
                }
            )
        }

        composable<Screen.AppContent> {
            AppContent(
                onPopBackStack = {
                    navController.popBackStack()
                }
            )
        }

        composable<Screen.IntentDemo> {
            IntentDemoScreen(
                onPopBackStack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
