package com.example.kmpcmp.room

// 在跨平台项目里，获取数据库实例的方式由各个平台分别实现。
// common / nonJs 只负责“统一入口”声明，真正的数据库路径和 Driver 由 Android、iOS、JVM 分别提供。
// 这里的 expect 函数声明由各端分别提供实际实现。
expect fun getDatabase(): AppDatabase
