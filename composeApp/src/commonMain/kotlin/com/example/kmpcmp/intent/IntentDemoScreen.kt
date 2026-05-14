package com.example.kmpcmp.intent

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun IntentDemoScreen() {
    // 模拟类似 Explicit Intent 和 startActivityForResult 的逻辑
    // 仅基于 Compose 的状态控制页面切换
    var currentScreen by remember { mutableStateOf("home") }
    var returnedMessage by remember { mutableStateOf("") }

    when(currentScreen) {
        "home" -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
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
            // Target 页面，可触发并携带数据返回
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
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
