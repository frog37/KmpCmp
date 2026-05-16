# Ktor 概览 — 本项目实现要点

本文档聚焦项目中与 Ktor Client 相关的实现细节与跨平台处理（只讲 Ktor 部分）。

**核心思路**

- 在 `commonMain` 中声明跨平台接口：`expect fun createHttpClient(): HttpClient`，由各平台在对应源集中提供 `actual` 实现。
  - 代码位置：[composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.kt)

- 所有平台的 `actual` 实现都统一安装相同的插件（至少包含 `ContentNegotiation` + `kotlinx.serialization` 和 `Logging`），以保证业务层对网络请求的调用在跨平台上行为一致。

---

**依赖与构建（摘要）**

- Ktor 版本与模块在 `gradle/libs.versions.toml` 中统一管理（例如 `ktor-client-core`、`ktor-client-okhttp`、`ktor-client-darwin`、`ktor-client-cio`、`ktor-client-js` 等）。
- 具体在模块依赖中声明的位置：
  - 项目依赖点（common 与各平台）：[composeApp/build.gradle.kts](composeApp/build.gradle.kts)

---

**平台实现要点**

- Android
  - Engine：`OkHttp`（实现见 [composeApp/src/androidMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.android.kt](composeApp/src/androidMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.android.kt)）。
  - 注意事项：必须在 AndroidManifest 中声明 `INTERNET` 权限，否则网络请求会在连接阶段失败（见 [composeApp/src/androidMain/AndroidManifest.xml](composeApp/src/androidMain/AndroidManifest.xml)）。

- iOS
  - Engine：`Darwin`（基于 `NSURLSession`），实现见 [composeApp/src/iosMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.ios.kt](composeApp/src/iosMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.ios.kt)。
  - iOS 平台和 commonMain 解耦：UI/业务在 commonMain 使用 `createHttpClient()`，不暴露具体 engine。

- 桌面 / JVM
  - Engine：`CIO`（Ktor 自带的 JVM 引擎），实现见 [composeApp/src/jvmMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.jvm.kt](composeApp/src/jvmMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.jvm.kt)。
  - 可选：也可以使用 OkHttp，但会引入额外依赖并改变运行时行为。

- Web / JS
  - Engine：`Js`（在浏览器中走 `fetch`/XHR），实现见 [composeApp/src/jsMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.js.kt](composeApp/src/jsMain/kotlin/com/example/kmpcmp/ktor/HttpClientFactory.js.kt)。
  - 注意：浏览器会受 CORS 限制，接口需允许跨域访问或通过代理解决。

---

**常用插件与序列化**

- ContentNegotiation + `kotlinx.serialization`：用于把 JSON 自动解析为 Kotlin 数据类（`@Serializable`）。数据模型示例： [composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/TodoDto.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/TodoDto.kt)。
- Logging：在各平台都安装了 `Logging` 插件（`LogLevel.INFO`），便于调试请求与响应。

---

**业务层的调用与示例**

- API 封装：`JsonPlaceholderApi` 把网络调用封装到独立类，负责发起请求并返回解析后的 DTO。实现及注释：
  - [composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/JsonPlaceholderApi.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/JsonPlaceholderApi.kt)
  - 示例调用使用 `client.get(url).body<T>()`，其中 `body()` 依赖 ContentNegotiation 去完成 JSON -> Kotlin 对象的转换。

- UI 示例：`KtorTodoScreen` 在 `commonMain` 使用 `createHttpClient()` 构造 `JsonPlaceholderApi` 并在 Compose 协程中发起请求（位于 [composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/KtorTodoScreen.kt](composeApp/src/commonMain/kotlin/com/example/kmpcmp/ktor/KtorTodoScreen.kt)）。
  - 注意：本示例为简洁起见在 Composable 内创建 client；生产环境建议通过依赖注入/单例共享 `HttpClient` 实例以复用连接池和减少资源创建开销。

---

**快速检查点（调试常见问题）**

- Android 上报错或无法联网：先检查 `INTERNET` 权限是否声明（参见 AndroidManifest），再检查网络安全配置（cleartext、证书等）。
- JS 上出现 CORS 错误：确认目标接口允许跨域或在开发时使用代理/后端转发。
- iOS 上出现请求异常：注意真机/模拟器的网络环境与 ATS（App Transport Security）配置。

---

如果你希望，我可以：

- 把本文件改为更详细的教程版本（包含代码片段与运行示例）；或
- 在代码里对某些行增加/修改注释（我已检查并保留你现有的注释，多数 `HttpClientFactory` 实现已含说明）。

