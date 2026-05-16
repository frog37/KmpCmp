package com.example.kmpcmp.ktor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Ktor Client 跨端示例页面：
 * - 点击按钮发起网络请求
 * - 展示 Loading / Error / Success
 *
 * ## 这个页面为什么能跨端？
 * - UI 使用 Compose Multiplatform（commonMain 可用）。
 * - 业务逻辑（API 调用 + DTO）也在 commonMain。
 * - 唯一平台相关的是 HttpClient 的 engine 选择，这在 expect/actual 中完成。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KtorTodoScreen(
    onPopBackStack: () -> Unit,
) {
    // 1) UI 状态：是否加载中
    var isLoading by remember { mutableStateOf(false) }

    // 2) UI 状态：请求成功的结果
    var todo by remember { mutableStateOf<TodoDto?>(null) }

    // 3) UI 状态：请求失败的错误信息
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Compose 提供的“与 UI 生命周期绑定的协程作用域”。
    val scope = rememberCoroutineScope()

    // API 对象：内部持有 HttpClient。
    // 注意：这里为了示例简洁直接在 Composable 内创建；真实项目一般用 DI 注入并复用 client。
    val api = remember {
        JsonPlaceholderApi(client = createHttpClient())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ktor Client 示例") },
                navigationIcon = {
                    // 这里沿用你现有 DetailScreen 的风格：用一个文字箭头返回
                    Button(onClick = onPopBackStack) { Text("<-") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = "点击按钮请求 JsonPlaceholder 的 /todos/1，并用 kotlinx.serialization 解析为 TodoDto。",
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        todo = null

                        try {
                            // suspend 函数会挂起协程，直到网络请求完成后才恢复执行
                            todo = api.fetchTodo1()
                        } catch (t: Throwable) {
                            errorMessage = t.message ?: t.toString()
                        } finally {
                            // finally 保证无论成功或异常，都在 fetchTodo1() 结束后执行
                            isLoading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
            ) {
                Text(if (isLoading) "加载中..." else "加载 Todo")
            }

            Spacer(Modifier.height(24.dp))

            when {
                isLoading -> {
                    CircularProgressIndicator()
                }

                errorMessage != null -> {
                    Text(
                        text = "请求失败：${errorMessage}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }

                todo != null -> {
                    // !! 是非空断言：告诉编译器我确定 todo 不为 null，直接解包为非空类型
                    val value = todo!!
                    Text(
                        text = "请求成功：\n" +
                            "userId = ${value.userId}\n" +
                            "id = ${value.id}\n" +
                            "title = ${value.title}\n" +
                            "completed = ${value.completed}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }

                else -> {
                    Text(
                        text = "尚未请求。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
