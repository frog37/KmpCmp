package com.example.kmpcmp

import androidx.compose.ui.window.ComposeUIViewController

/**
 * iOS 平台的应用入口函数。
 *
 * 职责说明：
 * - 这是 iOS 应用的 KMP Compose 集成点，由 Swift 代码（位于 iosApp/iosApp/iOSApp.swift）调用
 * - 使用 ComposeUIViewController 将 KMP 跨平台 Compose UI 包装成 iOS 原生的 UIViewController
 * - 返回一个 UIViewController，可以被 iOS 原生代码集成到应用的视图层级中
 *
 * 导航架构说明：
 * - 与 Android 不同，iOS 并不依赖 iOS 原生的 UINavigationController
 * - 导航完全由 Compose 的 NavController（位于 AppNavigation.kt）管理
 * - 返回手势（侧滑）会自动触发 NavController 的 popBackStack()，实现页面返回
 * - Compose for iOS 会自动处理这些手势与导航的集成
 *
 * @return UIViewController 类型的视图控制器，包含整个 KMP Compose 应用
 */
fun MainViewController() = ComposeUIViewController { App() }