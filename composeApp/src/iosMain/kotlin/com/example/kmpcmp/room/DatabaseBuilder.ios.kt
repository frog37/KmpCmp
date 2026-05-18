package com.example.kmpcmp.room

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

// iOS 端把数据库放在应用可写的 Application Support 目录，保证真机上可以正常创建锁文件。
@OptIn(ExperimentalForeignApi::class)
actual fun getDatabase(): AppDatabase {
    val fileManager = NSFileManager.defaultManager
    val appSupportUrl = fileManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    ) ?: error("Unable to resolve Application Support directory")

    val dbFilePath = appSupportUrl
        .URLByAppendingPathComponent("my_app.db")
        ?.path ?: error("Unable to build database path")

    return Room.databaseBuilder<AppDatabase>(
        name = dbFilePath,
        factory = { AppDatabaseCtor.initialize() }
    )
        .setDriver(BundledSQLiteDriver())
        .build()
}
