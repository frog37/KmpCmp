package com.example.kmpcmp.room

// Coroutines 文档见: docs/coroutines-overview.md（包含各平台实现与注意事项）

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// 这个页面直接演示 Room 的读写流程：读取列表、添加用户、刷新界面。
@Composable
fun RoomDemoScreen(database: AppDatabase) {
    // 从数据库拿到 DAO，再订阅用户列表变化。
    val userDao = database.userDao()
    
    // 【by 是 Kotlin 的"委托"关键字】
    // 这一行代码做了三件事：
    // 
    // 1. userDao.getAllUsers() 返回 Flow<List<User>>
    //    Flow 是 Kotlin 协程的响应式流，当数据库里的 users 表改变时，Flow 会自动发射新数据。
    //
    // 2. .collectAsState(initial = emptyList()) 把 Flow 转换成 Compose 的 State
    //    State 是 Compose 框架能监听的对象，State 中的值改变时，Compose 会自动重新绘制界面。
    //    initial = emptyList() 表示页面首次显示时先用空列表。
    //
    // 3. by 的含义：
    //    "by" 是 Kotlin 委托语法。这一行等价于：
    //      val state = collectAsState(...)
    //      val users: List<User>
    //          get() = state.value
    //    每次代码里读取 "users" 时，实际上是在读 state.value。
    //    当 state.value 变化（Flow 发来新数据）时，Compose 检测到变化，触发界面重绘。
    //
    // 【完整的数据流向】
    // 数据库改变 → Room 的 Flow 发射新数据 → State 接收 → Compose 感知 → 自动重绘界面（users 列表更新）
    val users by userDao.getAllUsers().collectAsState(initial = emptyList())
    
    // rememberCoroutineScope 提供一个协程作用域，生命周期与当前 Composable 绑定。
    // 点击按钮时用这个作用域启动协程来执行数据库操作（suspend 函数）。
    // 如果不用协程作用域，insert 这样的 suspend 函数无法直接调用。
    val coroutineScope = rememberCoroutineScope()
    
    // 【表单输入状态 — 使用 Compose 的状态管理】
    // remember 让这个变量的值在重组时保留（不会重置）。
    // mutableStateOf 把普通值转成 Compose 能监听的状态，当值改变时会触发界面重组。
    // var 用 by 委托语法与 mutableStateOf 绑定，这样写起来就像写普通变量。
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }

    // 【页面布局】
    // Column 把子组件竖排放置。
    // fillMaxSize() 让 Column 占满整个屏幕。
    // padding(16.dp) 给四周留出 16 像素的空白。
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // 页面标题。
        Text("Room KMP 跨端数据库演示", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        
        // 【用户姓名输入框】
        // OutlinedTextField 带边框的输入框。
        // value 绑定 name 状态，当用户输入时 name 值改变。
        // onValueChange { name = it } 每当输入变化时就更新 name 状态。
        // fillMaxWidth() 让输入框占满剩余宽度。
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("姓名") },
            modifier = Modifier.fillMaxWidth()
        )
        
        // 输入框之间的间隔。
        Spacer(modifier = Modifier.height(8.dp))
        
        // 【用户年龄输入框】
        // 逻辑同姓名输入框，onValueChange 把每次输入都存到 age 状态。
        OutlinedTextField(
            value = age,
            onValueChange = { age = it },
            label = { Text("年龄") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 【添加用户按钮】
        // 点击按钮触发 onClick 回调。
        Button(
            onClick = {
                // 把年龄字符串转成整数。toIntOrNull() 转换失败时返回 null，
                // ?: 0 表示如果是 null 就用 0 作为默认值。
                val ageInt = age.toIntOrNull() ?: 0
                
                // 验证姓名不为空再执行数据库操作。
                if (name.isNotBlank()) {
                    // 【用协程启动异步数据库操作】
                    // coroutineScope.launch 在后台启动一个协程。
                    // userDao.insert 是 suspend 函数（只能在协程里调用），
                    // 它会把数据写入数据库，写入期间不会阻塞主线程。
                    coroutineScope.launch {
                        userDao.insert(User(name = name, age = ageInt))
                        // 插入成功后清空表单，准备下一次输入。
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
        
        // 【用户列表 — 响应式刷新的核心】
        // LazyColumn 是 Compose 里的虚拟列表，只渲染屏幕可见的项，提高性能。
        // items(users) { user -> ... } 遍历 users 状态中的所有用户。
        // 这里的 users 是通过 Flow 和 collectAsState 绑定的，
        // 当数据库里的 users 表改变时，Flow 发射新数据，State 接收，
        // users 变量更新，Compose 检测到变化，自动调用 items 重新遍历并刷新列表。
        LazyColumn {
            items(users) { user ->
                // 【每个用户条目用 Card 包装，增加视觉层次感】
                // Card 是带边框和阴影的容器。
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    // 显示用户的 ID、名字、年龄。
                    // ID 是数据库自增生成的主键。
                    Text(
                        text = "ID: ${user.id} | Name: ${user.name} | Age: ${user.age}",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
