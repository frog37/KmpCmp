package com.example.kmpcmp.intent

import android.content.Context
import android.content.Intent
import android.net.Uri

import android.util.Log
import android.widget.Toast

// 你可以在 MainActivity 的 onCreate 中将这个变量赋值为 this
// Object/Global 变量方便跨端调用
var androidContext: Context? = null

actual fun openUrl(url: String) {
    val ctx = androidContext
    if (ctx == null) {
        Log.e("PlatformExt", "androidContext is null!")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) // 加上 Flag 保底
        ctx.startActivity(intent)
    } catch (e: Exception) {
        Log.e("PlatformExt", "Failed to openUrl", e)
        Toast.makeText(ctx, "没有找到可以打开网页的应用：" + e.message, Toast.LENGTH_SHORT).show()
    }
}

actual fun shareText(text: String) {
    val ctx = androidContext
    if (ctx == null) {
        Log.e("PlatformExt", "androidContext is null!")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "分享到...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    } catch (e: Exception) {
        Log.e("PlatformExt", "Failed to shareText", e)
        Toast.makeText(ctx, "分享失败：" + e.message, Toast.LENGTH_SHORT).show()
    }
}
