package com.example.kmpcmp.intent

// 声明跨端能力，各个平台去实现具体逻辑
expect fun openUrl(url: String)

expect fun shareText(text: String)
