import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// ================== 插件声明 ==================
plugins {
    // Kotlin 多平台插件，核心插件，用于支持多平台编译
    alias(libs.plugins.kotlinMultiplatform)
    // Android 应用程序插件，用于构建 Android 模块
    alias(libs.plugins.androidApplication)
    // Compose Multiplatform 插件，用于支持跨平台 UI
    alias(libs.plugins.composeMultiplatform)
    // Compose 编译器插件，用于处理 @Composable 注解
    alias(libs.plugins.composeCompiler)
    // Compose 热重载插件，用于开发时实时预览 UI 变化 (目前导致编译错误，且需要 Kotlin 2.1.20+)
    // alias(libs.plugins.composeHotReload)
    // Kotlin 序列化插件，用于支持 JSON 等数据的序列化
    alias(libs.plugins.kotlinSerialization)
    // KSP (Kotlin Symbol Processing) 插件，用于 Room 等库的代码生成
    alias(libs.plugins.ksp)
    // Room 数据库插件，用于配置 Room
    alias(libs.plugins.room)
    // SQLDelight 插件，用于 Web(JS) 数据库实现
    alias(libs.plugins.sqldelight)
}

// ================== Android 特定配置 ==================
android {
    namespace = "com.example.kmpcmp" // Android 包命名空间
    // 获取编译 SDK 版本
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.kmpcmp" // 应用 ID
        minSdk = libs.versions.android.minSdk.get().toInt() // 最低 SDK 版本
        targetSdk = libs.versions.android.targetSdk.get().toInt() // 目标 SDK 版本
        versionCode = 1 // 版本号
        versionName = "1.0" // 版本名称
    }
    packaging {
        resources {
            // 排除可能引起冲突的元数据文件
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false // 发布版本是否开启代码混淆 (此处为关闭)
        }
    }
    compileOptions {
        // 设置 Java 编译版本兼容性
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// ================== Compose 桌面端配置 ==================
compose.desktop {
    application {
        mainClass = "com.example.kmpcmp.MainKt" // 桌面应用入口类

        nativeDistributions {
            // 设置打包格式：macOS (Dmg), Windows (Msi), Linux (Deb)
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.example.kmpcmp" // 包名
            packageVersion = "1.0.0" // 包版本
        }
    }
}

// ================== Kotlin 多平台配置 ==================
kotlin {
    // --- Android 目标配置 ---
    androidTarget {
        compilerOptions {
            // 设置 JVM 目标版本为 11，确保兼容性
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // --- iOS 目标配置 ---
    // 同时支持真机 (Arm64) 和模拟器 (SimulatorArm64)
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp" // 生成的 Framework 名称
            isStatic = true // 静态链接，通常用于 Compose Multiplatform
            // 设置 iOS Bundle ID，确保唯一性
            freeCompilerArgs += listOf("-Xbinary=bundleId=com.example.kmpcmp")
        }
    }

    // --- JVM (桌面端) 目标配置 ---
    jvm()

    // --- Web (JS) 目标配置 ---
    js {
        browser()
        binaries.executable()
    }
}

    // --- 依赖管理 ---
    // 这里是为了防止原有的结构被破坏，通过追加 ksp 依赖。接下来原有的 sourceSets 不变
kotlin {
    applyDefaultHierarchyTemplate() // 启用默认层次结构

    sourceSets {
        val nonJsMain by creating {
            dependsOn(commonMain.get())
        }

        val webMain by getting { // webMain 已存在，使用 getting 而非 creating
            dependsOn(commonMain.get())
        }

        androidMain {
            dependsOn(nonJsMain)
        }

        jvmMain {
            dependsOn(nonJsMain)
        }

        // 让所有 native 目标（包括 iOS）都依赖 nonJsMain
        nativeMain {
            dependsOn(nonJsMain)
        }

        jsMain {
            dependsOn(webMain)
        }

        // --- 公共主代码 (所有平台共享) ---
        commonMain.dependencies {
            // Compose 核心 (跨平台)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)

            // 导航与序列化
            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.serialization.json)

            // 状态管理 (跨平台)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }

        nonJsMain.dependencies {
            implementation(libs.androidx.room.runtime)
            implementation(libs.sqlite.bundled)
        }

        // --- Android 特定依赖 ---
        androidMain.dependencies {
            // Android 专属 UI 预览
            implementation(libs.compose.uiToolingPreview)

            // 嵌入 Compose 到 Android Activity
            implementation(libs.androidx.activity.compose)

            // Android 平台推荐的 SQLite 实现 (替代 bundled)
        }

        // --- JVM (桌面端) 特定依赖 ---
        jvmMain.dependencies {
            // 引入当前操作系统的 Compose 依赖
            implementation(compose.desktop.currentOs)

            // Swing 协程支持 (仅限桌面端)
            implementation(libs.kotlinx.coroutinesSwing)

            // 桌面端通常需要 bundled sqlite，因为桌面没有内置 SQLite
            // implementation(libs.sqlite.bundled) // 已经在 commonMain 中提供
        }

        // --- iOS 特定依赖 (如果未自动处理) ---
        // iOS 通常也需要 bundled sqlite
        nativeMain.dependencies {
            // implementation(libs.sqlite.bundled) // 已经在 nonJsMain 中提供
        }

        jsMain.dependencies {
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.sqljs.driver)
            implementation(npm("sql.js", "1.10.1"))
        }
    }
}

// ================== Room 数据库 KSP 配置 ==================
// 为不同平台启用 Room 的代码生成处理器
dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspJvm", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

sqldelight {
    databases {
        create("WebDatabase") {
            packageName.set("com.example.kmpcmp.webdb")
        }
    }
}

// Room 插件配置
room {
    // 设置数据库 Schema 导出的目录
    schemaDirectory("$projectDir/schemas")
}

// 将 sql.js 的 WASM 文件复制到 JS 资源目录，确保 webpack devServer 能正确提供该文件
// 说明：sql.js 使用 WebAssembly，需要同时提供 `sql-wasm.wasm`（二进制）
//       和可选的 loader `sql-wasm.js`。如果浏览器无法访问 wasm 文件，
//       会出现 404 或 "both async and sync fetching of the wasm failed" 的错误，
//       导致 sql.js 初始化失败，进而使 `initSqlDriver(...).await()` 永远不返回，
//       你的页面会一直显示加载指示器（就是你看到的转圈）。
tasks.named<ProcessResources>("jsProcessResources") {
    dependsOn(":kotlinNpmInstall")
    // 将构建目录下的 sql.js 的 wasm 文件包含到 js 静态资源中，
    // 以便 devServer / 静态服务器可以直接提供该文件。
    from(rootProject.layout.buildDirectory.file("js/node_modules/sql.js/dist/sql-wasm.wasm"))
    // 如果需要，也可以把 loader js 一并复制出来：
    // from(rootProject.layout.buildDirectory.file("js/node_modules/sql.js/dist/sql-wasm.js"))
}

// ========== 自动生成 JS 入口 HTML（避免手动维护 index.html）=========
// 说明：此任务在构建时生成一个最小的 `index.html` 和 `styles.css`，
//       用于开发服务器或简单部署。它默认只把 `composeApp.js` 注入页面，
//       不会改动 wasm 的加载路径。因此必须确保 wasm 已被复制到
//       页面可访问的位置（见上面的 `jsProcessResources`）。
val generateJsIndexHtml = tasks.register<DefaultTask>("generateJsIndexHtml") {
    val outputDir = layout.buildDirectory.dir("generated/jsResources")
    val indexHtml = outputDir.get().file("index.html")
    val stylesCss = outputDir.get().file("styles.css")
    outputs.files(indexHtml, stylesCss)

    doLast {
        outputDir.get().asFile.mkdirs()
        // 生成最小 HTML：仅加载你的 bundle。若你想通过 locateFile 指定 wasm
        // 路径或在 HTML 中显式引入 sql-wasm.js，请在这里修改模板以先加载 sql-wasm.js。
        indexHtml.asFile.writeText(
            """
            |<!DOCTYPE html>
            |<html lang="en">
            |<head>
            |    <meta charset="UTF-8">
            |    <meta name="viewport" content="width=device-width, initial-scale=1.0">
            |    <title>KmpCmp</title>
            |    <link type="text/css" rel="stylesheet" href="styles.css">
            |</head>
            |<body>
            |<canvas id="ComposeTarget"></canvas>
            |<script type="application/javascript" src="composeApp.js"></script>
            |</body>
            |</html>
            """.trimMargin()
        )
        stylesCss.asFile.writeText(
            """
            |html, body {
            |    margin: 0;
            |    padding: 0;
            |    width: 100%;
            |    height: 100%;
            |    overflow: hidden;
            |}
            |canvas#ComposeTarget {
            |    display: block;
            |    width: 100%;
            |    height: 100%;
            |}
            """.trimMargin()
        )
    }
}

// ================== 全局依赖配置 (主要用于 Android) ==================
dependencies {
    // Compose UI 调试工具
    debugImplementation(libs.compose.uiTooling)
    // Android 核心 Kotlin 扩展
    implementation(libs.androidx.core.ktx)
    // Android 支持库 (AppCompat)
    implementation(libs.androidx.appcompat)

    // --- 网络请求库 Retrofit ---
    // Retrofit 核心库，用于处理网络请求
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    // Retrofit Gson 转换器，用于自动将 JSON 数据解析为 Kotlin 对象
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // --- 协程 ---
    // 核心协程库，用于异步操作
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    // Android 平台协程支持
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // --- Jetpack Compose 核心和必要依赖 (Android 特定版本) ---
    // 引入 Compose BOM (Bill of Materials) 以统一 Compose 库版本
    val composeBom = platform("androidx.compose:compose-bom:2024.04.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // 集成 Activity 和 Compose
    implementation("androidx.activity:activity-compose:1.9.0")
    // ViewModel 支持
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.0")

    // 测试依赖
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}