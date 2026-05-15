package com.example.kmpcmp.intent

// 导入 iOS 原生 Foundation 框架的 NSURL 类，用于处理 URL 对象
import platform.Foundation.NSURL
// 导入 iOS 原生 UIKit 框架的 UIApplication 类，用于访问应用程序单例
import platform.UIKit.UIApplication
// 导入 iOS 原生 UIKit 框架的 UIActivityViewController 类，用于系统分享面板
import platform.UIKit.UIActivityViewController

/**
 * **iOS 平台 Intent 实现** (iosMain)
 *
 * **文件位置**：`composeApp/src/iosMain/kotlin/com/example/kmpcmp/intent/PlatformExt.ios.kt`
 *
 * **设计意图**：
 * 实现 commonMain 中定义的 expect 函数，使用 iOS 原生 UIKit API。
 * iOS 中没有 Android 的 Intent 概念，而是直接通过 UIApplication 和
 * ViewController 来启动应用和展示分享面板。
 *
 * **iOS vs Android 的差异**：
 * - Android：使用 Intent 对象来描述操作和数据，系统根据 Intent 选择应用
 * - iOS：直接调用 UIApplication 的方法，或展示 UIViewController
 *
 * **Kotlin/Native 和 iOS 互操作**：
 * - platform.* 前缀表示这些是 iOS 原生的 Objective-C/Swift 框架
 * - Kotlin/Native 编译器会生成能直接调用 iOS API 的代码
 * - Kotlin 的对象会自动映射到 Objective-C 对象
 */

/**
 * **打开 URL - iOS 实现**
 *
 * **工作流程**：
 * 1. 把字符串 URL 转换为 iOS 的 NSURL 对象
 * 2. 检查设备是否能打开这个 URL（比如检查是否安装了支持的应用）
 * 3. 调用 UIApplication.openURL()
 * 4. iOS 系统启动合适的应用来打开这个 URL
 *
 * **iOS URL Schemes 概念**：
 * iOS 应用在 Info.plist 中声明它支持的 URL Schemes
 * 例如：
 * - "https://" → Safari 浏览器（或默认浏览器）
 * - "maps://" → Apple Maps
 * - "tel://" → Phone 应用
 * - "sms://" → Messages 应用
 * - 自定义 scheme 如 "myapp://action?params=value"
 *
 * 当调用 openURL(url) 时，iOS 查找能处理该 scheme 的应用
 *
 * @param url 要打开的网址，例如 "https://www.android.com"
 */
actual fun openUrl(url: String) {
    // 【步骤 1：将字符串 URL 转换为 iOS 的 NSURL 对象】
    // 
    // NSURL 是 iOS 中表示 URL 的标准类（Objective-C/Swift）
    // Kotlin/Native 会自动把 Kotlin String 参数对应到 iOS 的 NSString
    // 
    // NSURL(string = url) 的含义：
    // - 调用 NSURL 的构造方法 (类似 NSURL(string:) 在 Swift 中)
    // - 参数 string: url 指定 URL 的字符串表示
    // - 返回一个 NSURL 对象，或 null（如果 URL 格式无效）
    val nsUrl = NSURL(string = url)

    // 【步骤 2：检查设备是否能打开这个 URL】
    //
    // 为什么要检查？
    // - canOpenURL() 返回 true 表示设备中存在能处理这个 URL scheme 的应用
    // - 返回 false 表示没有合适的应用
    // - 如果直接尝试打开不支持的 scheme，可能会导致：
    //   1. 运行时警告
    //   2. 应用行为异常
    //   3. 用户体验变差
    //
    // canOpenURL() 的实现原理：
    // iOS 系统扫描设备中所有安装的应用
    // 检查它们的 Info.plist 中是否有支持当前 URL scheme 的声明
    //
    // 例如，若要支持打开网址，应用需要在 Info.plist 中声明：
    // <key>CFBundleURLTypes</key>
    // <array>
    //   <dict>
    //     <key>CFBundleURLSchemes</key>
    //     <array>
    //       <string>https</string>
    //       <string>http</string>
    //     </array>
    //   </dict>
    // </array>
    if (UIApplication.sharedApplication.canOpenURL(nsUrl)) {
        // 【步骤 3：调用 openURL 打开链接】
        //
        // UIApplication.sharedApplication 是 iOS 应用的单例对象
        // 类似于 Android 中的全局应用上下文
        //
        // openURL(url:, options:, completionHandler:) 的参数：
        // 1. url: NSURL - 要打开的 URL
        // 2. options: Dictionary - 配置选项（这里传空字典，使用默认配置）
        // 3. completionHandler: ((Bool) -> Void)? - 回调闭包
        //    - 当应用打开完成时调用
        //    - Bool 参数表示是否成功
        //    - 这里传 null 表示不需要回调
        //
        // 这个方法是现代 iOS API（替代了旧版 openURL(url:))
        // 优势：
        // - 支持配置选项
        // - 异步执行，可以获取完成状态
        // - 更符合现代 iOS 开发规范
        UIApplication.sharedApplication.openURL(
            url = nsUrl,
            options = emptyMap<Any?, Any>(),  // 传递空的配置选项（使用默认行为）
            completionHandler = null          // 不需要在打开完成后做什么
        )
    }
}

/**
 * **分享文本 - iOS 实现**
 *
 * **工作流程**：
 * 1. 创建 UIActivityViewController，指定要分享的内容
 * 2. 从当前应用的主窗口获取根 ViewController
 * 3. 用根 ViewController 模态弹出分享面板
 * 4. 用户选择分享渠道后，文本被发送给对应应用
 *
 * **UIActivityViewController 的作用**：
 * 这是 iOS 中展示分享面板的标准方式
 * 它会列出：
 * - 社交应用：WeChat、QQ、Telegram、WhatsApp 等
 * - 通讯应用：Mail、Messages 等
 * - 其他：Copy（复制）、Save Image（保存）等
 *
 * **modally present 的含义**：
 * - Modal（模态）表示弹窗阻挡了后面的界面，用户必须先关闭它
 * - 对应 Android 中 Dialog 的概念
 * - animated = true 表示有动画效果（从底部滑出）
 *
 * @param text 要分享的文本，例如 "This is shared from KMP!"
 */
actual fun shareText(text: String) {
    // 【步骤 1：初始化系统分享控制器】
    //
    // UIActivityViewController 是 iOS 用来展示分享面板的标准 Controller
    // 它会自动扫描设备中的应用，找出支持分享的应用
    //
    // 构造参数：
    // - activityItems: List<Any> - 要分享的内容数组
    //   这里传 listOf(text)，即一个包含文本的列表
    //   你可以传多个内容，比如 listOf(text, imageUrl)
    //   UIActivityViewController 会把这些内容一起分享给接收应用
    //
    // - applicationActivities: List<UIActivity>? - 自定义分享活动
    //   通常传 null 表示只使用系统提供的分享方式
    //   如果要添加自定义分享（如"发送到我的服务器"），可以创建 UIActivity 子类
    val activityController = UIActivityViewController(
        activityItems = listOf(text),      // 要分享的内容
        applicationActivities = null       // 使用系统默认的分享方式
    )

    // 【步骤 2：获取应用的主窗口根视图控制器】
    //
    // UIApplication.sharedApplication.keyWindow：获取应用的主窗口（UIWindow）
    // .rootViewController：获取这个窗口的根视图控制器
    //
    // 为什么需要这个？
    // - 在 iOS 中，要展示任何 ViewController（包括分享面板），
    //   必须从现有的 ViewController 上调用 presentViewController()
    // - rootViewController 是应用界面树的顶点，从这里可以展示任何 ViewController
    //
    // 可选链（?.）的含义：
    // - keyWindow 可能是 null（虽然很少见）
    // - rootViewController 也可能是 null
    // - ?.presentViewController() 表示如果前面的对象是 null，整个链式调用就被跳过
    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController

    // 【步骤 3：从根 ViewController 模态展示分享面板】
    //
    // presentViewController(controller:, animated:, completion:)：
    // 这是 iOS 展示模态窗口的标准方法
    //
    // 参数含义：
    // - activityController: 要展示的 ViewController（分享面板）
    // - animated: Boolean - 展示时是否有动画
    //   - true：面板从底部向上滑动（UX 更友好）
    //   - false：直接显示（很少用）
    // - completion: (() -> Void)? - 展示完成后的回调
    //   - 当动画完成、面板完全展示时触发
    //   - null 表示不需要回调
    //
    // 完整的分享流程：
    // 1. 分享面板弹出
    // 2. 用户选择分享方式（如微信）
    // 3. iOS 启动那个应用，把内容传给它
    // 4. 用户在该应用中完成分享
    // 5. 用户返回到原应用
    rootViewController?.presentViewController(
        activityController,    // 要展示的 ViewController
        animated = true,       // 带动画效果
        completion = null      // 展示完成后无需回调
    )
}