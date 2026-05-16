package com.example.kmpcmp.nav

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 首页示例组件
 *
 * 这个屏幕展示了如何使用 Scaffold 搭建基本页面结构，
 * 以及如何通过回调函数处理导航事件。
 *
 * @param onNavigateToDetail 一个回调函数，用于处理从 Home 跳转到 Detail 的导航。
 *                           将导航逻辑提升（hoist）到这里，遵循了单一职责原则，
 *                           使 UI 组件更纯粹，有利于提高代码的复用性和降低耦合。
 *                           参数 Int 代表传递给详情页的用户ID或其他标识。
 */
@OptIn(ExperimentalMaterial3Api::class) // 标记：使用实验性 API 需要显式授权
@Composable
fun HomeScreen(
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToCoroutine: () -> Unit,
    onNavigateToKtorTodo: () -> Unit,
    onNavigateToAppContent: () -> Unit,
    onNavigateToIntentDemo: () -> Unit,
) {
    // Scaffold 提供了标准的 Material Design 布局结构（如 TopBar, Body, FAB 等）
    Scaffold(
        // 顶部应用栏：定义页面的标题和顶部样式
        topBar = {
            TopAppBar(
                title = { Text("首页") },
                // 使用 Material Theme 的颜色方案，确保适配深色模式
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        // paddingValues 包含了 Scaffold 内部组件（如 TopBar）产生的内边距
        // 必须将其应用到内容区域，防止内容被 TopBar 遮挡
        Column(
            modifier = Modifier
                .fillMaxSize()             // 填满整个屏幕可用空间
                .padding(paddingValues)    // [关键] 应用 Scaffold 的内边距
                .padding(16.dp),           // 额外添加 16dp 的通用边距，美观
            horizontalAlignment = Alignment.CenterHorizontally, // 内容水平居中
            verticalArrangement = Arrangement.Center           // 内容垂直居中
        ) {
            // 展示标题文本，使用 Material Theme 的排版样式
            Text("这是 Compose Multiplatform 的 NavHost 示例", style = MaterialTheme.typography.titleMedium)

            // 垂直间距，用于分隔标题和按钮
            Spacer(modifier = Modifier.height(32.dp))

            // 点击按钮时，触发回调函数，并传递参数 10086
            // 这里不直接执行导航，而是通知调用者“我想去详情页”，由调用者决定如何导航
            Button(onClick = { onNavigateToDetail(10086) }) {
                Text("跳转到详情页 (带参数)")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = onNavigateToCoroutine) {
                Text("进入 Coroutine 示例")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = onNavigateToKtorTodo) {
                Text("进入 Ktor Client 示例")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = onNavigateToAppContent) {
                Text("进入 DataBase 示例")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = onNavigateToIntentDemo) {
                Text("进入 Intent 示例")
            }
        }
    }
}