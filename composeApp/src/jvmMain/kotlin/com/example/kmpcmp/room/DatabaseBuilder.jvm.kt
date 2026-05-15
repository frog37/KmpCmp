package com.example.kmpcmp.room

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.nio.file.Paths

// JVM 端把数据库写到本机用户目录下的固定位置。
actual fun getDatabase(): AppDatabase {
    // 兼容没有 user.home 的极端环境，默认回退到当前目录。
    val userHome = System.getProperty("user.home") ?: "."
    val dbFile = Paths.get(userHome, ".local", "share", "my_app.db").toFile()
    // 确保父目录存在，否则数据库文件无法创建。
    dbFile.parentFile?.mkdirs()
    println(dbFile.absolutePath)
    // 桌面端没有 Android Context，所以和 iOS 一样直接传文件路径，再通过 factory 初始化数据库实例。
    // 使用 Room 的 KMP 数据库构造器初始化实例。
    return Room.databaseBuilder<AppDatabase>(
        name = dbFile.absolutePath,
        factory = { AppDatabaseCtor.initialize() }
    )
    .setDriver(BundledSQLiteDriver())
    .build()
}
