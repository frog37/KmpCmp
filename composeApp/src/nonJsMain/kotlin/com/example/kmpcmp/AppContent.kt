package com.example.kmpcmp

import androidx.compose.runtime.Composable
import com.example.kmpcmp.room.RoomDemoScreen
import com.example.kmpcmp.room.getDatabase

@Composable
actual fun AppContent() {
    // 应用入口直接挂载 Room 演示页，并注入当前平台的数据库实例。
    RoomDemoScreen(database = getDatabase())
}
