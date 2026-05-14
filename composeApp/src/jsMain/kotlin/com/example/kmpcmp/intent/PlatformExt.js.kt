package com.example.kmpcmp.intent

import kotlinx.browser.window

actual fun openUrl(url: String) {
    window.open(url, "_blank")
}

actual fun shareText(text: String) {
    // Web 环境下虽然有 navigator.share() API，但它必须在 HTTPS 下才能用，且需要用户严格触发
    // 为了防止不支持或者本地调试报错，最推荐的方式是展现一个含有你要分享内同的浏览器弹窗 / Alert
    window.alert("【模拟网页端分享】\n请手动复制以下内容：\n\n$text")
}
