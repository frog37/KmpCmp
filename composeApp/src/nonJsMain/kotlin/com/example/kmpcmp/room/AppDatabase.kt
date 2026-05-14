package com.example.kmpcmp.room

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase

// 这是 Room 的数据库定义入口。
// 这里不直接实现数据库逻辑，而是告诉 Room：
// 1. 当前数据库包含哪些实体；
// 2. 数据库版本是多少；
// 3. 由哪个构造器对象来完成 KMP 场景下的初始化。
// Room 会根据这些声明生成底层实现代码。
@Database(entities = [User::class], version = 1)
// KMP 场景下，Room 需要通过这个构造器对象完成数据库实例的创建。
// 不同平台的实际初始化细节会由各自的 actual 实现配合完成。
@ConstructedBy(AppDatabaseCtor::class)
abstract class AppDatabase : RoomDatabase() {
    // 对外暴露用户表对应的 DAO。
    // 外部代码通过这个入口执行插入、查询等数据库操作，
    // 而不是直接操作数据库连接本身。
    abstract fun userDao(): UserDao
}
