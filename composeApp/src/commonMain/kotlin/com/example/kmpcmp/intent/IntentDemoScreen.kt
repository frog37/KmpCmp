package com.example.kmpcmp.intent

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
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
@Composable
fun IntentDemoScreen() {
    // 【状态管理：模拟 Explicit Intent 的页面堆栈】
    //
    // when(currentScreen) 的逻辑类似于：
    // - Activity A 调用 startActivity(Intent(this, Activity B)) 时，
    //   Android 系统会在返回栈中压入 Activity B，再返回时弹出
    //
    // 这里用 Compose 状态模拟：
    // - currentScreen = "target" 时显示目标页面
    // - 点击返回按钮时 currentScreen = "home" 回到主页
    // 
    // 这实际上是 Explicit Intent 的 Compose 等价物
    var currentScreen by remember { mutableStateOf("home") }
    
    // 【返回数据模拟：类似 startActivityForResult】
    //
    // Android 中的 startActivityForResult 工作流：
    // 1. Activity A 启动 Activity B：startActivityForResult(intent, requestCode)
    // 2. Activity B 做完事情后调用 setResult(resultCode, data)
    // 3. 返回到 Activity A 时，onActivityResult() 回调会收到 data
    //
    // 这里用 Compose 状态模拟返回数据：
    // - returnedMessage 保存从目标页面返回的数据
    // - 目标页面的返回按钮把数据赋给 returnedMessage
    // - 主页面读取 returnedMessage 显示返回的数据
    var returnedMessage by remember { mutableStateOf("") }

    when(currentScreen) {
        // 【主页面：展示三个 Intent 演示按钮】
        "home" -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // 显示从目标页面返回的数据
                Text(text = "Received Message: $returnedMessage", modifier = Modifier.padding(bottom = 16.dp))

                // 【按钮 1：显式 Intent 模拟 - 页面导航】
                // 点击时仅修改状态，Compose 自动重组并显示目标页面
                // 这模拟了 Android 中的 Explicit Intent：
                //   startActivity(Intent(this, TargetActivity::class.java))
                Button(onClick = { currentScreen = "target" }) {
                    Text("1. Navigate to Target (No Args)")
                }

                // 【按钮 2：隐式 Intent - 打开浏览器】
                // 调用通过 expect/actual 定义的跨平台函数 openUrl()
                // 各平台在接收到这个调用时，用自己的原生 API 打开浏览器：
                // - Android: Intent.ACTION_VIEW
                // - iOS: UIApplication.openURL()
                // - JVM: Desktop.getDesktop().browse()
                // - Web: window.open()
                Button(onClick = {
                    openUrl("https://www.android.com")
                }) {
                    Text("2. Implicit Intent: Open Browser")
                }

                // 【按钮 3：隐式 Intent - 分享文本】
                // 调用通过 expect/actual 定义的跨平台函数 shareText()
                // 各平台用自己的分享机制：
                // - Android: Intent.ACTION_SEND → 系统分享选择器
                // - iOS: UIActivityViewController → 分享面板
                // - JVM: 剪贴板（因为桌面没有分享概念）
                // - Web: alert()（因为浏览器沙箱限制）
                Button(onClick = {
                    shareText("This is shared from KMP!")
                }) {
                    Text("3. Implicit Intent: Share Text")
                }
            }
        }
        
        // 【目标页面：接收导航、执行业务逻辑、返回数据】
        "target" -> {
            // 这个页面模拟被 Explicit Intent 启动的 Activity
            // 在 Android 中，这对应于一个独立的 Activity 类
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text("Here is the Target Screen!")
                Spacer(modifier = Modifier.height(16.dp))
                
                // 【返回按钮：模拟 finish() 或 setResult()】
                // Android 中完整的返回流程：
                // 1. 调用 setResult(RESULT_OK, resultIntent.putExtra("data", value))
                // 2. 调用 finish()
                // 3. 系统触发前一个 Activity 的 onActivityResult()
                //
                // 这里模拟为：
                // 1. 赋值 returnedMessage（类似 putExtra）
                // 2. 修改 currentScreen = "home"（类似 finish()）
                // 3. Compose 自动重组，主页面读取 returnedMessage（类似 onActivityResult）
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
