package com.example.kmpcmp.intent

/**
 * **跨平台 Intent 能力定义** (commonMain)
 *
 * **文件位置**：`composeApp/src/commonMain/kotlin/com/example/kmpcmp/intent/PlatformExt.kt`
 *
 * **设计意图**：
 * 在 Kotlin Multiplatform 中，使用 expect/actual 机制定义一套统一的 API，
 * 允许各平台用最原生的方式实现相同的功能。
 *
 * **expect 关键字的含义**：
 * - 这个函数在 commonMain 中声明，但没有具体实现
 * - 编译时，编译器会确保每个平台（Android、iOS、JVM、Web）都提供了一个 actual 实现
 * - 如果某个平台没有提供 actual 实现，编译会失败
 *
 * **为什么用 expect/actual？**
 * 1. 类型安全：commonMain 代码通过类型系统验证平台实现的正确性
 * 2. 灵活性：每个平台可以用不同的底层 API 实现同一个功能
 * 3. 代码复用：commonMain 中的 UI 代码可以无条件地调用这些函数
 */

/**
 * 打开 URL 的跨平台接口
 *
 * **各平台的实现方式**：
 * - Android: Intent.ACTION_VIEW 隐式 Intent → 系统选择浏览器
 * - iOS: UIApplication.openURL()  → 系统打开应用
 * - JVM: Desktop.getDesktop().browse() → 系统默认浏览器
 * - Web: window.open(url, "_blank") → 新标签页打开
 *
 * @param url 要打开的网址，通常是 http:// 或 https:// 开头
 */
expect fun openUrl(url: String)

/**
 * 分享文本的跨平台接口
 *
 * **各平台的实现方式**：
 * - Android: Intent.ACTION_SEND 隐式 Intent → 系统分享选择器（如微信、QQ、邮件等）
 * - iOS: UIActivityViewController → 系统分享面板
 * - JVM: Toolkit.getDefaultToolkit().systemClipboard → 复制到剪贴板
 * - Web: window.alert() → 弹窗显示（无法真正分享）
 *
 * 💡 **为什么各平台实现不同？**
 * 每个平台的分享机制完全不同：
 * - 移动平台（Android/iOS）有丰富的第三方应用集成
 * - 桌面平台（JVM）没有原生分享机制，只能用剪贴板曲线救国
 * - Web 平台受限于浏览器沙箱，无法访问本地应用
 *
 * @param text 要分享的文本内容
 */
expect fun shareText(text: String)
