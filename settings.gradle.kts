rootProject.name = "KmpCmp"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

gradle.beforeProject {
    // 配置 Foojay 插件使用阿里云镜像下载 Node.js / JDK
    // 这能解决 node-vxx.x.x.tar.gz 下载慢的问题
    System.setProperty("org.gradle.internal.http.proxy.host", "maven.aliyun.com")
    System.setProperty("org.gradle.internal.http.proxy.port", "80")

    // 或者更直接地，设置 Foojay 的镜像源（推荐）
    System.setProperty("org.gradle.java.installations.repository", "https://maven.aliyun.com/repository/public")
}
// --- 以上是新增内容 ---

rootProject.name = "KmpCmp"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        // 1. 优先使用阿里云镜像
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")

        // 2. 原有的仓库配置作为备选
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        // 1. 优先使用阿里云镜像
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/google")

        // 2. 原有的仓库配置作为备选
        google()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":composeApp")