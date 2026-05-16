package com.example.kmpcmp

import androidx.compose.runtime.Composable

/**
 * KMP Multiplatform 的不确定声明。
 *
 * 【设计模式】
 * 这是 Kotlin Multiplatform 中的 expect/actual 模式：
 * - expect 关键字在 commonMain 中署执，声明一个抽象的接口
 * - actual 关键字在平台特定源集中提供具体实现
 * - 编译器会根据目标平台重新子编译时自动选择对应的 actual 实现
 *
 * 【演化示例】
 * 1. 编译为 Android 时：
 *    expect fun AppContent() → nonJsMain/AppContent.kt 的 actual 实现
 * 
 * 2. 编译为 iOS 时：
 *    expect fun AppContent() → nonJsMain/AppContent.kt 的 actual 实现
 *
 * 3. 编译为 JVM/Desktop 时：
 *    expect fun AppContent() → nonJsMain/AppContent.kt 的 actual 实现
 *
 * 4. 编译为 Web/JS 时：
 *    expect fun AppContent() → jsMain/AppContent.js.kt 的 actual 实现
 *
 * 【文件结构】
 * src/
 *   ├─ commonMain/
 *   │   └─ kotlin/
 *   │       └─ AppContent.kt          ←←← 这个文件（expect 声明）
 *   ├─ androidMain/           ➡➡➡ 会使用 nonJsMain 中的 actual
 *   ├─ iosMain/               ➡➡➡ 会使用 nonJsMain 中的 actual
 *   ├─ jvmMain/               ➡➡➡ 会使用 nonJsMain 中的 actual
 *   ├─ jsMain/                ➡➡➡ 会使用 jsMain 中的 actual
 *   ├─ webMain/               ➡➡➡ 会使用 jsMain 中的 actual
 *   └─ nonJsMain/
 *       └─ kotlin/
 *           └─ AppContent.kt      ←←← 这个文件（actual 实现, 用于非 JS 平台）
 *   └─ jsMain/
 *       └─ kotlin/
 *           └─ AppContent.js.kt  ←←← 这个文件（actual 实现, 用于 JS 平台）
 *
 * 【expect 声明的特点】
 * - 月不有函数体（嗲号带了 =的不可能），只有声明
 * - 编译时如果找不到对应的 actual 实现，编译器会报错
 * - 不可以在 commonMain 中有其他平台特定的 actual 布局
 */
@Composable
expect fun AppContent(onPopBackStack: () -> Unit)
