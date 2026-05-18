package com.example.kmpcmp.intent

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * **Intent 演示屏幕** (commonMain)
 *
 * **文件位置**：`composeApp/src/commonMain/kotlin/com/example/kmpcmp/intent/IntentDemoScreen.kt`
 *
 * **设计意图**：
 * 演示如何在 Compose Multiplatform 中使用跨平台的 Intent 能力。
 * 这个屏幕展示了三种 Intent 使用场景：
 * 1. 显式 Intent (Explicit)：页面间导航（完全在 Compose 内实现）
 * 2. 隐式 Intent (Implicit)：打开浏览器（调用系统应用）
 * 3. 隐式 Intent (Implicit)：分享文本（调用系统分享机制）
 *
 * **Android Intent 回顾**：
 * - **显式 Intent**：明确指定要启动的组件 (e.g., Intent(this, DetailActivity::class.java))
 * - **隐式 Intent**：声明要执行的动作，让系统选择合适的 App (e.g., Intent(Intent.ACTION_VIEW))
 *
 * **本屏幕中**：
 * - 使用 Compose 状态（mutableStateOf）模拟显式 Intent 的页面切换
 * - 调用 openUrl() 和 shareText() 模拟隐式 Intent 的系统调用
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntentDemoScreen(
    onPopBackStack: () -> Unit,
) {
    var currentScreen by remember { mutableStateOf("home") }
    var returnedMessage by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Intent 示例") },
                navigationIcon = {
                    // 类似 React Navigation 的 navigation.goBack()；通常由上层传入 navController.popBackStack() 来返回上一个页面。
                    // 如果想实现类似 navigation.popToTop() 的效果，Compose Navigation 通常用
                    // navController.navigate("home") { popUpTo(navController.graph.startDestinationId); launchSingleTop = true }
                    // 或 navController.popBackStack("home", inclusive = false) 回到指定路由。
                    Button(onClick = onPopBackStack) {
                        Text("<-")
                    }
                }
            )
        }
    ) { paddingValues ->
        when (currentScreen) {
            "home" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp)
                ) {
                    Text(text = "Received Message: $returnedMessage", modifier = Modifier.padding(bottom = 16.dp))

                    Button(onClick = { currentScreen = "target" }) {
                        Text("1. Navigate to Target (No Args)")
                    }

                    Button(onClick = {
                        openUrl("https://www.android.com")
                    }) {
                        Text("2. Implicit Intent: Open Browser")
                    }

                    Button(onClick = {
                        shareText("This is shared from KMP!")
                    }) {
                        Text("3. Implicit Intent: Share Text")
                    }
                }
            }

            "target" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp)
                ) {
                    Text("Here is the Target Screen!")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = {
                        returnedMessage = "Hello, I am the returned data!"
                        currentScreen = "home"
                    }) {
                        Text("Return with Data")
                    }
                }
            }
        }
    }
}
