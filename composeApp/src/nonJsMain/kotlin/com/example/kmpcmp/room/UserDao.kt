package com.example.kmpcmp.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// DAO 层负责定义对 users 表的增删改查入口。
@Dao
interface UserDao {
    // 插入一条用户记录。
    @Insert
    suspend fun insert(user: User)

    // 查询所有用户，并用 Flow 让界面自动感知数据变化。
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>
}
