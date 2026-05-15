package com.example.kmpcmp.intent

import java.awt.Desktop
import java.net.URI
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/**
 * **JVM（桌面）平台 Intent 实现** (jvmMain)
 *
 * **文件位置**：`composeApp/src/jvmMain/kotlin/com/example/kmpcmp/intent/PlatformExt.jvm.kt`
 *
 * **设计意图**：
 * 实现 commonMain 中定义的 expect 函数，使用 Java 桌面 API (AWT)。
 * JVM 平台没有移动设备的 Intent 概念，也没有固有的分享面板。
 * 因此我们用平台最自然的方式来实现：
 * - 打开 URL：调用系统默认浏览器
 * - 分享文本：复制到系统剪贴板
 *
 * **为什么用 java.awt 而不是 java.swing？**
 * - AWT 是更低级的基础库，提供系统集成功能
 * - java.awt.Desktop 是 AWT 提供的系统集成工具
 * - Swing 是建立在 AWT 之上的高级 GUI 框架，适合构建应用 UI
 * - 这里我们只需要系统级别的操作（打开浏览器、访问剪贴板），用 AWT 即可
 */

/**
 * **打开 URL - JVM 实现**
 *
 * **工作流程**：
 * 1. 获取系统 Desktop 实例
 * 2. 调用 browse() 方法打开 URL
 * 3. 系统默认浏览器会打开这个 URL
 *
 * **Desktop 类的作用**：
 * java.awt.Desktop 提供对系统桌面的访问
 * 功能包括：
 * - browse(URI)：打开默认浏览器
 * - mail(URI)：打开默认邮件客户端
 * - open(File)：用默认应用打开文件
 * - print(File)：用默认应用打印文件
 *
 * **与 Android Intent 的对比**：
 * - Android：用 Intent.ACTION_VIEW 让系统选择，用户可能看到选择器
 * - JVM：直接调用默认浏览器，简洁但不灵活
 *
 * @param url 要打开的网址，例如 "https://www.android.com"
 */
actual fun openUrl(url: String) {
    try {
        // 【Desktop.getDesktop()】
        // 获取当前系统的 Desktop 实例（单例）
        // browse(URI) 告诉系统用默认浏览器打开 URI
        // 这个调用是异步的，浏览器启动后方法立即返回
        Desktop.getDesktop().browse(URI(url))
    } catch (e: Exception) {
        // 可能的异常：系统不支持、没有浏览器、URL 格式错误
        e.printStackTrace()
    }
}

/**
 * **分享文本 - JVM 实现**
 *
 * **为什么不能真正分享？**
 * 桌面操作系统（Windows/macOS/Linux）没有内置的"分享"机制：
 * - 移动系统：iOS/Android 有固有的分享面板
 * - 桌面系统：没有这样的系统级别框架
 *
 * **最实用的替代方案：复制到剪贴板**
 * - 用户可以从剪贴板粘贴到任何应用
 * - 这是桌面应用的通用做法
 * - 例如：截图工具、色彩拾取工具等都用这个模式
 *
 * @param text 要分享（复制到剪贴板）的文本
 */
actual fun shareText(text: String) {
    try {
        // 【StringSelection】
        // 实现 Transferable 接口，用于在剪贴板中表示文本
        // 剪贴板系统需要通过 Transferable 来获取数据格式
        val stringSelection = StringSelection(text)

        // 【Toolkit.getDefaultToolkit().systemClipboard】
        // Toolkit.getDefaultToolkit()：获取平台相关工具包
        //   - Windows：WindowsToolkit
        //   - macOS：LWCToolkit
        //   - Linux：XToolkit
        // .systemClipboard：系统全局剪贴板（单例）
        //   所有应用共享，写入的内容可被任何应用访问
        // .setContents(contents, owner)：
        //   - contents：要写入的数据（StringSelection）
        //   - owner：null 表示不关心后续事件
        Toolkit.getDefaultToolkit().systemClipboard.setContents(stringSelection, null)

        println("（桌面端分享）已成功将内容复制到系统剪贴板: $text")
    } catch (e: Exception) {
        // 可能的异常：系统不支持、安全管理器禁止
        e.printStackTrace()
    }
}
