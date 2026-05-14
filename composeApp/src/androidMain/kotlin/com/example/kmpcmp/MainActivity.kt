package com.example.kmpcmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.kmpcmp.intent.androidContext


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidContext = applicationContext
        // 开启 Android 的全面屏（沉浸式）边缘到边缘布局
        enableEdgeToEdge()
        // 设置 Android 界面的根内容
        setContent {
            // 调用在 commonMain 中编写的跨平台 App() 组件
            App()
        }
    }
}

// Android Studio 专用的 Compose 视图预览
@Preview
@Composable
fun AppAndroidPreview() {
    App()
}