package com.example.kmpcmp.intent

import android.content.Context
import android.content.Intent
import android.net.Uri

import android.util.Log
import android.widget.Toast

var androidContext: Context? = null

/**
 * **Android 平台 Intent 实现** (androidMain)
 *
 * **文件位置**：`composeApp/src/androidMain/kotlin/com/example/kmpcmp/intent/PlatformExt.android.kt`
 *
 * **设计意图**：
 * 实现 commonMain 中定义的 expect 函数，使用 Android 原生 Intent API。
 * 这是 Android 特定平台代码，利用 Android 系统的隐式 Intent 机制
 * 来启动浏览器和分享应用。
 *
 * **为什么需要全局 Context？**
 * Android 的 Intent 启动必须在 Context 对象上调用 startActivity()。
 * 因为：
 * - Context 代表应用的执行环境，包含应用沙盒信息和系统服务入口
 * - startActivity() 是 Context 的方法，必须有 Context 才能调用
 * - 这个 Context 在 MainActivity 中初始化并保存在全局变量里
 *
 * **var vs val 的选择**：
 * - androidContext 是 var（可变），因为它需要在 MainActivity.onCreate() 中赋值
 * - 如果是 val（不可变），无法赋值就无法运行
 */

/**
 * **打开 URL - Android 实现**
 *
 * **工作流程**：
 * 1. 创建一个 Intent，指定动作为 ACTION_VIEW（表示"查看内容"）
 * 2. 把 URL 作为数据 (Uri) 传给 Intent
 * 3. Android 系统查找所有可以处理 ACTION_VIEW 的应用
 * 4. 如果有多个应用（如浏览器很多），弹出选择器让用户选择
 * 5. 用户选择后，系统启动该应用并传递 URL
 *
 * **为什么是隐式 Intent？**
 * - 我们不知道用户装了哪个浏览器（可能是 Chrome、Firefox、Edge 等）
 * - 我们只告诉 Android："我要查看一个网页"
 * - Android 负责找到合适的应用来打开
 * - 这就是隐式 Intent 的含义
 *
 * **vs 显式 Intent**：
 * 显式 Intent 用法示例：
 *   Intent(this, TargetActivity::class.java)  // 明确指定目标
 *
 * @param url 要打开的网址，例如 "https://www.android.com"
 */

actual fun openUrl(url: String) {
    // 获取全局保存的 Context
    val ctx = androidContext
    
    // 如果 Context 为空，说明 MainActivity 还没初始化或初始化失败
    if (ctx == null) {
        Log.e("PlatformExt", "androidContext is null!")
        return
    }
    
    try {
        // 【创建 Implicit Intent】
        // Intent(Intent.ACTION_VIEW, Uri.parse(url)) 的含义：
        // - ACTION_VIEW：这是一个标准的 Android Intent Action，表示"打开/查看某个内容"
        // - Uri.parse(url)：把字符串 URL 转换成 Android Uri 对象
        //   例如："https://www.android.com" → Uri 对象
        // 
        // Android 系统看到这个 Intent 后会：
        // 1. 在设备中所有已安装的应用中查找
        // 2. 找出所有在 AndroidManifest.xml 中声明可以处理 ACTION_VIEW 的应用
        // 3. 通常是浏览器应用
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        
        // 【Intent.FLAG_ACTIVITY_NEW_TASK】
        // 为什么要加这个 Flag？
        //
        // Context.startActivity() 有两种用途：
        // 1. 从 Activity 内启动另一个 Activity（会自动放入当前 Task）
        // 2. 从非 Activity 的地方启动 Activity（需要 FLAG_ACTIVITY_NEW_TASK）
        //
        // 这里的 androidContext 通常是 Application Context（全局应用上下文），
        // 不是特定某个 Activity 的 Context，所以需要这个 Flag。
        //
        // 没有这个 Flag，可能会导致：
        //   AndroidRuntimeException: Calling startActivity() from outside an Activity
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        
        // 【startActivity(intent)】
        // 通知 Android 系统启动指定的应用
        // 系统会：
        // 1. 找到能处理这个 Intent 的应用
        // 2. 若有多个，弹出选择器让用户选
        // 3. 启动选中的应用，并把这个 Intent 的数据（URL）传递给它
        ctx.startActivity(intent)
        
    } catch (e: Exception) {
        // 如果出现异常（如没有浏览器、URL 格式错误等），捕获并告知用户
        Log.e("PlatformExt", "Failed to openUrl", e)
        Toast.makeText(ctx, "没有找到可以打开网页的应用：" + e.message, Toast.LENGTH_SHORT).show()
    }
}

/**
 * **分享文本 - Android 实现**
 *
 * **工作流程**：
 * 1. 创建一个 Intent，指定动作为 ACTION_SEND（表示"分享内容"）
 * 2. 把要分享的文本放入 Intent 的 Extra 中
 * 3. 使用 Intent.createChooser() 创建选择器
 * 4. 系统弹出分享面板，列出所有支持 ACTION_SEND 的应用
 * 5. 用户选择后，文本被传递给该应用
 *
 * **常见的分享目标**：
 * - QQ、微信、WhatsApp：社交应用
 * - Gmail、邮件：邮件应用
 * - Chrome、FireFox：浏览器（可分享链接）
 * - 短信、Telegram：通讯应用
 * - Facebook、Twitter：社交网络
 *
 * **ACTION_SEND vs ACTION_SEND_MULTIPLE**：
 * - ACTION_SEND：分享单个内容（文本、图片等）
 * - ACTION_SEND_MULTIPLE：分享多个文件
 *
 * @param text 要分享的文本，例如 "This is shared from KMP!"
 */
actual fun shareText(text: String) {
    val ctx = androidContext
    
    if (ctx == null) {
        Log.e("PlatformExt", "androidContext is null!")
        return
    }
    
    try {
        // 【创建分享 Intent】
        val intent = Intent(Intent.ACTION_SEND).apply {
            // 【type = "text/plain"】
            // MIME type 告诉 Android 我们要分享的内容类型
            // "text/plain" 表示纯文本
            // 
            // 其他常见 MIME type：
            // - "image/*"：任意图片格式
            // - "image/png"：特定 PNG 图片
            // - "application/pdf"：PDF 文件
            // - "*/*"：任意类型
            //
            // 系统根据 MIME type 过滤能处理这个内容的应用
            // 只有声明了能处理 "text/plain" 的应用才会出现在分享面板中
            type = "text/plain"
            
            // 【putExtra(EXTRA_TEXT, text)】
            // 把分享的内容放入 Intent 的数据包中
            // EXTRA_TEXT 是 Android 的标准 Key，所有分享应用都知道在这里找文本内容
            // 其他常见 Extra：
            // - Intent.EXTRA_SUBJECT：邮件标题
            // - Intent.EXTRA_EMAIL：收件人邮箱
            // - Intent.EXTRA_STREAM：文件路径（用于分享文件）
            putExtra(Intent.EXTRA_TEXT, text)
        }
        
        // 【Intent.createChooser(intent, title)】
        // 创建一个选择器 Intent
        //
        // 为什么要用 createChooser？
        // - 直接调用 startActivity(intent) 会在有多个应用时弹出选择器
        // - 但选择器的标题和样式由系统决定，可能不一致
        // - createChooser() 创建一个标准的、外观一致的选择器，并能设置标题
        //
        // 选择器的功能：
        // 1. 列出所有支持 ACTION_SEND 和 type="text/plain" 的应用
        // 2. 用户点击某个应用
        // 3. 系统启动该应用，把 Intent 数据（文本）传给它
        // 4. 用户在该应用中完成分享操作（发送、保存、复制等）
        val chooser = Intent.createChooser(intent, "分享到...")
        
        // 【FLAG_ACTIVITY_NEW_TASK】
        // 理由同 openUrl()，因为是从非 Activity Context 启动
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        
        // 启动分享选择器
        ctx.startActivity(chooser)
        
    } catch (e: Exception) {
        Log.e("PlatformExt", "Failed to shareText", e)
        Toast.makeText(ctx, "分享失败：" + e.message, Toast.LENGTH_SHORT).show()
    }
}
