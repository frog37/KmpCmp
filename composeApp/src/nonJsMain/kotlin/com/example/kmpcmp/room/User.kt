package com.example.kmpcmp.room

import androidx.room.Entity
import androidx.room.PrimaryKey

// 这个实体类对应 Room 中的 users 表。
// Room 会根据这里的字段生成建表和映射代码。
@Entity(tableName = "users")
data class User(
    // 主键自增，0 表示插入时由数据库自动分配 id。
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    // 用户姓名。
    val name: String,
    // 用户年龄。
    val age: Int
)
