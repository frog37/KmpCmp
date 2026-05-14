package com.example.kmpcmp.intent

// 导入 iOS 原生 Foundation 框架的 NSURL 类，用于处理 URL 对象
import platform.Foundation.NSURL
// 导入 iOS 原生 UIKit 框架的 UIApplication 类，用于访问应用程序单例
import platform.UIKit.UIApplication
// 导入 iOS 原生 UIKit 框架的 UIActivityViewController 类，用于系统分享面板
import platform.UIKit.UIActivityViewController

/**
 * 打开 URL 的实际实现 (iOS 端)
 * 对应 commonMain 中定义的 expect fun openUrl(url: String)
 */
actual fun openUrl(url: String) {
    // 1. 将字符串类型的 url 转换为 iOS 原生需要的 NSURL 对象
    val nsUrl = NSURL(string = url)

    // 2. 检查当前设备是否可以打开该 URL (例如：检查是否安装了能处理该协议的 App)
    //    这可以避免尝试打开不支持的链接导致崩溃
    if (UIApplication.sharedApplication.canOpenURL(nsUrl)) {
        // 3. 使用 UIApplication 的 openURL 方法打开链接
        //    注意：这里使用了带有 options 和 completionHandler 的新版 API，
        //    替代了旧版已废弃的 openURL(url: NSURL) 方法，更加安全且符合现代 iOS 开发规范。
        UIApplication.sharedApplication.openURL(
            url = nsUrl,
            options = emptyMap<Any?, Any>(), // 传递空的配置选项
            completionHandler = null         // 不需要回调处理，设为 null
        )
    }
}

/**
 * 分享文本的实际实现 (iOS 端)
 * 对应 commonMain 中定义的 expect fun shareText(text: String)
 */
actual fun shareText(text: String) {
    // 1. 初始化系统分享控制器 (UIActivityViewController)
    //    activityItems: 要分享的内容列表，这里放入了文本字符串
    //    applicationActivities: 自定义的活动列表，传 null 表示只使用系统默认的服务 (如微信、短信、拷贝等)
    val activityController = UIActivityViewController(
        activityItems = listOf(text),
        applicationActivities = null
    )

    // 2. 获取当前应用的主窗口根视图控制器
    //    在 iOS 中，展示弹窗（Present）必须基于一个现有的 ViewController
    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController

    // 3. 如果获取到了根视图控制器，则模态展示分享面板
    //    animated = true 表示展示时有动画效果
    rootViewController?.presentViewController(activityController, animated = true, completion = null)
}