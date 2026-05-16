package com.example.kmpcmp

// Coroutines 文档见: docs/coroutines-overview.md（包含各平台实现与注意事项）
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

/**
 * JS 平台实际实现的 AppContent。
 *
 * **文件位置：** `composeApp/src/jsMain/kotlin/com/example/kmpcmp/AppContent.js.kt`
 *
 * 与默认的内存数据库实现不同，这里使用 PersistedJsSqlDriver 在页面刷新后恢复数据。
 * 恢复机制：创建新数据库 → 执行 Schema 建表 → 从 localStorage 读取旧数据 → 重新 INSERT。
 */
@Composable
actual fun AppContent(onPopBackStack: () -> Unit) {
    // 数据库实例，初始为 null 表示尚未初始化完成
    var database by remember { mutableStateOf<WebDatabase?>(null) }
    // PersistedJsSqlDriver 实例，用于在数据变更时调用 saveUsers()
    var driver by remember { mutableStateOf<PersistedJsSqlDriver?>(null) }
    // 初始化失败的错误信息
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            // 1. 创建新的内存数据库并执行 Schema 建表
            val persistedDriver = PersistedJsSqlDriver.create(WebDatabase.Schema)
            driver = persistedDriver
            val db = WebDatabase(persistedDriver)
            database = db

            // 2. 从 localStorage 读取之前保存的用户数据并重新插入
            // 这样刷新页面后数据不会丢失，同时避开了 sql.js db.export() 的协程崩溃问题
            // 这一步是“恢复层”，不会依赖浏览器快照，而是重新构建当前表的行数据。
            val oldUsers = PersistedJsSqlDriver.loadUsers()
            oldUsers.forEach { (name, age) ->
                db.userQueries.insertUser(name, age)
            }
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
            SqlDelightDemoScreen(
                database = db,
                driver = driver,
                onPopBackStack = onPopBackStack,
            )
        }
    }
}

/**
 * SQLDelight Web 数据库演示主屏幕。
 *
 * @param database SQLDelight 生成的 WebDatabase 实例
 * @param driver PersistedJsSqlDriver，用于在每次数据变更后持久化保存
 */
@Composable
fun SqlDelightDemoScreen(
    database: WebDatabase,
    driver: PersistedJsSqlDriver?,
    onPopBackStack: () -> Unit,
) {
    val userQueries = database.userQueries

    // 当前用户列表的 UI 状态
    var users by remember { mutableStateOf<List<Users>>(emptyList()) }

    val coroutineScope = rememberCoroutineScope()

    // 输入框状态
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }

    // 从数据库读取全部用户并刷新 UI
    fun refreshUsers() {
        users = userQueries.selectAll().executeAsList()
    }

    // 组件首次挂载时读取一次用户列表
    LaunchedEffect(Unit) {
        refreshUsers()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedButton(
            onClick = onPopBackStack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("← 返回")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("SQLDelight Web 数据库演示", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("姓名") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = age,
            onValueChange = { age = it },
            label = { Text("年龄") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val ageLong = age.toLongOrNull() ?: 0L
                if (name.isNotBlank()) {
                    coroutineScope.launch {
                        // 3. 插入新用户
                        userQueries.insertUser(name, ageLong)
                        // 4. 刷新列表显示
                        refreshUsers()
                        // 5. 将当前全部用户序列化保存到 localStorage
                        // 这是持久化的关键：完全绕过 sql.js 的 db.export()，
                        // 用纯 Kotlin 字符串操作，和协程零冲突
                        // 所以页面刷新后仍然能通过上面的恢复逻辑把数据补回来。
                        val allUsers = userQueries.selectAll()
                            .executeAsList()
                            .map { it.name to it.age }
                        driver?.saveUsers(allUsers)
                        // 清空输入框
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

        LazyColumn {
            items(users, key = { it.id }) { user ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        text = "ID: ${user.id} | Name: ${user.name} | Age: ${user.age}",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
