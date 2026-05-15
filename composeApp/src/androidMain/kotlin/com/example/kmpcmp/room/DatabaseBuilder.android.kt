package com.example.kmpcmp.room

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.kmpcmp.intent.androidContext

// 这是 expect 函数 getDatabase() 在 Android 平台上的具体实现。
// Android 应用拥有独立的应用沙盒，数据库文件存放在这个沙盒目录下，
// 卸载应用时数据也会一起被清理，这是 Android 系统的设计。
actual fun getDatabase(): AppDatabase {
    // 第一步：获取 Android Context。
    // 这个 Context 是在应用启动时从外部注入的全局对象，
    // 它持有应用沙盒信息和各种系统服务的入口。
    // 使用 requireNotNull 确保 Context 不为 null，否则数据库创建会失败。
    val context = requireNotNull(androidContext) { "androidContext is null" }
    
    // 第二步：向 Android Context 请求数据库文件路径。
    // 这里让数据库落在应用沙盒的标准 databases 目录中，符合 Android 的文件管理习惯。
    // getDatabasePath() 会返回应用沙盒内的标准数据库目录路径。
    // 这个位置是 /data/data/{packageName}/databases/my_app.db。
    val dbFile = context.getDatabasePath("my_app.db")
    
    // 第三步：创建 Room 数据库构造器。
    // 传入 Context 让 Room 能访问应用文件系统，
    // 传入绝对路径让 Room 知道数据库文件存放的具体位置。
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = dbFile.absolutePath
    )
    // 第四步：设置 SQLite 驱动 —— Room 必须依赖驱动才能运作。
    // 
    // 【为什么 Room 必须配置驱动？】
    // Room 本质上是一个 ORM（对象关系映射）框架，它不是真正的数据库。
    // Room 的工作流程是：
    //   1. 你定义 @Entity、@Dao、@Query 等注解
    //   2. Room 在编译时生成 SQL 语句
    //   3. 执行时把这些 SQL 语句交给底层的 SQLite 数据库执行
    //   4. SQLite 需要通过「驱动」这个中间层来读写磁盘上的数据库文件
    // 如果没有驱动，Room 生成的 SQL 就没办法真正执行。
    //
    // 【BundledSQLiteDriver 的特点】
    // BundledSQLiteDriver 是 Jetbrains 官方提供的 SQLite 驱动实现，
    // 它的 SQLite 库直接编译进 apk 里（不依赖系统 SQLite）。
    // 这样做的好处是：
    //   - 不会受 Android 系统版本影响（不同 Android 版本的 SQLite 版本不一样）
    //   - 确保行为的一致性和稳定性
    //   - 在跨平台项目（KMP）中，所有平台用同一份 SQLite 源码编译，数据兼容性更好
    // 
    // 【其他平台也需要驱动】
    // iOS、JVM 等平台的 DatabaseBuilder 也需要各自调用 .setDriver()
    // 来指定对应平台的 SQLite 驱动实现。
    .setDriver(BundledSQLiteDriver())
    // 第五步：完成数据库对象的构造和初始化，返回可用的 AppDatabase 实例。
    .build()
}
