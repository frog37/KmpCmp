package com.example.kmpcmp.room

// 在跨平台项目里，获取数据库实例的方式由各个平台分别实现。
// 由于 Room 基于 SQLite，不同平台需要构建各自的数据库路径和 Driver。
// 这里的 expect 函数声明由各端分别提供实际实现。
expect fun getDatabase(): AppDatabase
