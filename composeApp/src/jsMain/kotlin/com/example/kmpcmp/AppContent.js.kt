package com.example.kmpcmp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.kmpcmp.webdb.WebDatabase
import com.example.kmpcmp.webdb.Users
import kotlinx.coroutines.launch

// 应用主内容（JS 平台实际实现）
@Composable
actual fun AppContent() {
    // 使用可变状态保存数据库实例，初始为 null（表示尚未准备好）
    var database by remember { mutableStateOf<WebDatabase?>(null) }
    // 保存持久化驱动，用于在数据变更后导出保存
    var driver by remember { mutableStateOf<PersistedJsSqlDriver?>(null) }
    // 保存初始化失败的错误信息
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val persistedDriver = PersistedJsSqlDriver.create(WebDatabase.Schema)
            driver = persistedDriver
            database = WebDatabase(persistedDriver)
        } catch (e: Throwable) {
            errorMessage = e.message ?: "数据库初始化失败"
            println("数据库初始化失败: ${e.stackTraceToString()}")
        }
    }

    val db = database
    val err = errorMessage
    when {
        err != null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "初始化失败: $err",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        db == null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        else -> {
            SqlDelightDemoScreen(database = db, onPersist = { driver?.persist() })
        }
    }
}

// 演示 SQLDelight Web 数据库的主屏幕
@Composable
fun SqlDelightDemoScreen(database: WebDatabase, onPersist: () -> Unit) {
    // 获取对 users 表的查询接口
    val userQueries = database.userQueries

    // 保存当前用户列表的状态，初始为空列表
    var users by remember { mutableStateOf<List<Users>>(emptyList()) }

    // 用于在点击按钮时启动协程执行数据库写操作
    val coroutineScope = rememberCoroutineScope()

    // 文本输入框的状态：姓名和年龄
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }

    // 从数据库读取所有用户并更新状态的辅助函数
    fun refreshUsers() {
        users = userQueries.selectAll().executeAsList()
    }

    // 组件首次组合时读取一次用户列表
    LaunchedEffect(Unit) {
        refreshUsers()
    }

    // 整体布局：垂直排列
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // 标题
        Text("SQLDelight Web 数据库演示", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))

        // 姓名输入框
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("姓名") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 年龄输入框（文本形式，提交时会尝试转换为 Long）
        OutlinedTextField(
            value = age,
            onValueChange = { age = it },
            label = { Text("年龄") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 添加用户按钮：在协程中执行插入并刷新列表
        Button(
            onClick = {
                val ageLong = age.toLongOrNull() ?: 0L
                if (name.isNotBlank()) {
                    coroutineScope.launch {
                        userQueries.insertUser(name, ageLong)
                        refreshUsers()
                        onPersist()
                        // 插入成功后清空输入框
                        name = ""
                        age = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("添加用户")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 用户列表：使用 LazyColumn 渲染可滚动列表
        LazyColumn {
            items(users, key = { it.id }) { user ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    // 每行显示用户的 id、姓名和年龄
                    Text(
                        text = "ID: ${user.id} | Name: ${user.name} | Age: ${user.age}",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
