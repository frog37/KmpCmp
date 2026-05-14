package com.example.kmpcmp.room

import androidx.room.RoomDatabaseConstructor

// 这是 Room 在 Kotlin Multiplatform 场景下使用的数据库构造器声明。
// Room 需要先知道“如何创建 AppDatabase 的实例”，但真正的创建细节会由平台侧补齐。
// 因此这里用 expect 先声明一个统一入口，等各个平台再提供 actual 实现或生成代码来完成初始化。
// 这样 common 层只关心数据库模型和访问接口，不需要直接依赖具体平台的数据库创建方式。
expect object AppDatabaseCtor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
