package com.example.kmpcmp.intent

import kotlinx.browser.window

actual fun openUrl(url: String) {
    window.open(url, "_blank")
}

actual fun shareText(text: String) {
    // 同 jsMain，WasmJs 的分享我们也回退使用弹窗提供文字
    window.alert("【模拟网页端分享】\n请手动复制以下内容：\n\n$text")
}
