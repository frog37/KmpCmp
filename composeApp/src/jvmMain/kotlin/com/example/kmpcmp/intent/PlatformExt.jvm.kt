package com.example.kmpcmp.intent

import java.awt.Desktop
import java.net.URI
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

actual fun openUrl(url: String) {
    try {
        Desktop.getDesktop().browse(URI(url))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

actual fun shareText(text: String) {
    // 桌面端没有类似于手机的“原生分享底板组件”
    // 最常见的处理方式是直接把文本复制到剪贴板，方便用户粘贴
    try {
        val stringSelection = StringSelection(text)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(stringSelection, null)
        println("（桌面端分享）已成功将内容复制到系统剪贴板: $text")
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
