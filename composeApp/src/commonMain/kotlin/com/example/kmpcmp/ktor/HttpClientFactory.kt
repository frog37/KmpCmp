package com.example.kmpcmp.ktor

import io.ktor.client.HttpClient

/**
 * 跨平台 HttpClient 的工厂（expect/actual）。
 *
 * 这是你学习 KMP + Ktor 的核心点之一：
 *
 * ## 为什么需要 expect/actual？
 * Ktor Client 本身是跨平台的，但它必须依赖「平台对应的 Engine」才能真正发起网络请求：
 * - Android 最常用：OkHttp engine
 * - iOS：Darwin engine（基于 NSURLSession）
 * - Desktop/JVM：CIO engine（Ktor 自家的纯 Kotlin/JVM engine）
 * - Web/JS：Js engine（浏览器 fetch / XHR）
 *
 * Engine 是平台特定实现，无法在 commonMain 里统一选择。
 *
 * ## 设计方式
 * - commonMain 只声明 `expect fun createHttpClient(): HttpClient`
 * - 每个平台源集提供 `actual fun createHttpClient()`，在里面选择对应 engine 并安装相同的插件。
 */
expect fun createHttpClient(): HttpClient
