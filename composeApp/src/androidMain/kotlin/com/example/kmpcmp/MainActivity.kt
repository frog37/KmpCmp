package com.example.kmpcmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.kmpcmp.intent.androidContext


/**
 * Android 平台的应用入口 Activity 类。
 *
 * 职责说明：
 * - 这是 Android 应用的主要入口点，继承自 AndroidX 的 ComponentActivity
 * - 负责接收 Android 系统的生命周期回调
 * - 初始化 Compose 框架，将 KMP 共享的 Compose UI（App() 函数）挂载到 Android Activity 上
 * - 通过 enableEdgeToEdge() 开启沉浸式布局，使应用 UI 延伸到状态栏和导航栏区域
 *
 * 导航架构说明：
 * - 这个 Activity 本身不直接负责导航逻辑，导航通过 NavController（位于 AppNavigation.kt）管理
 * - App() 函数会调用 AppContent()，而 AppContent() 最终会创建 NavHost 和 AppNavigation()
 * - Android 的后退按钮会自动被 NavController 处理，用于页面出栈
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 保存全局 Android Context，用于后续平台特定操作（如 Room 数据库初始化）
        androidContext = applicationContext
        
        // [关键] 开启 Android 的全面屏沉浸式边缘到边缘布局
        // 这使应用 UI 可以延伸到系统 UI 后面，提供更现代的视觉体验
        enableEdgeToEdge()
        
        // [关键] 将 KMP 跨平台 Compose 应用的根组件（App()）设置为 Activity 的内容
        // setContent 是 ComponentActivity 提供的方法，用于启动 Compose 框架并初始化 UI
        setContent {
            // 调用在 commonMain 中编写的跨平台 App() 组件
            // App() 内部会设置主题、创建根布局、并调用 AppContent()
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