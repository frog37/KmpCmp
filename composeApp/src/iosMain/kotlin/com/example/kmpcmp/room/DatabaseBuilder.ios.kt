package com.example.kmpcmp.room

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import platform.Foundation.NSHomeDirectory

// iOS 端把数据库放在用户主目录下，保证应用重启后数据仍然存在。
actual fun getDatabase(): AppDatabase {
    // iOS 端数据库文件路径。
    // NSHomeDirectory() 返回当前用户的主目录，数据库放在这里会被应用沙盒保护。
    val dbFilePath = NSHomeDirectory() + "/my_app.db"
    println(dbFilePath)
    
    // 【为什么 iOS 的参数和 Android 不同？】
    // 
    // Android 端：Room.databaseBuilder<AppDatabase>(
    //     context = context,      ← Android 有 Context 对象
    //     name = dbFile.absolutePath
    // )
    //
    // iOS 端：Room.databaseBuilder<AppDatabase>(
    //     name = dbFilePath,      ← 直接传文件路径，因为 iOS 没有 Context 这个概念
    //     factory = { AppDatabaseCtor.initialize() }  ← iOS 需要这个参数
    // )
    //
    // 【区别 1：为什么 iOS 没有 context 参数？】
    // Android 的 Context 是 Android 系统特有的对象，提供了应用沙盒、文件访问、系统服务等入口。
    // iOS 没有这样的统一 Context 对象，文件路径可以直接用。
    // Room 在 KMP 里根据平台不同，自动调整参数列表，这是 expect/actual 机制的优势。
    //
    // 【区别 2：为什么 iOS 有 factory 参数，Android 没有？】
    // 在 KMP 的 Room 里，数据库实例的创建方式由各平台决定。
    // 
    // Android 端：Room.databaseBuilder 的签名是：
    //     fun <T : RoomDatabase> databaseBuilder(
    //         context: Context,
    //         name: String
    //     ): RoomDatabaseBuilder<T>
    //     ↑ Android 的 API 签名本身就没有 factory 参数，Room 利用 Context 完成初始化
    //
    // iOS 端：Room.databaseBuilder 的签名是：
    //     fun <T : RoomDatabase> databaseBuilder(
    //         name: String,
    //         factory: () -> T
    //     ): RoomDatabaseBuilder<T>
    //     ↑ iOS 的 API 签名没有 context，需要通过 factory lambda 来初始化
    // 这里的 factory 会在 Room 需要创建数据库对象时回调 AppDatabaseCtor.initialize()。
    //
    // 【Android 能用 factory 吗？】
    // 答：不能。Android 版本的 Room.databaseBuilder 编译期就不允许这个参数。
    //    这是因为 KMP 中同一个函数名 databaseBuilder 在不同平台的实现签名不同。
    //    编译时，Android 代码只能看到 Android 版本的签名，iOS 代码只能看到 iOS 版本的签名。
    //    所以 Android 不能传 factory，iOS 也不能传 context。
    //
    // 【设计原理】
    // Room 在设计 KMP 支持时，充分利用了各平台的原生能力：
    // - Android：有 Context 和应用沙盒机制，Room 直接用 Context 初始化，更简洁
    // - iOS：没有 Context，需要通过工厂函数间接初始化
    // - JVM：类似 iOS，也用 factory 参数
    //
    // 这样每个平台的代码都能发挥原生优势，避免多余的适配层。
    return Room.databaseBuilder<AppDatabase>(
        name = dbFilePath,
        factory = { AppDatabaseCtor.initialize() }
    )
    .setDriver(BundledSQLiteDriver())
    .build()
}
