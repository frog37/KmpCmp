package com.example.kmpcmp.coroutines

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * ============================================================================
 * 【协程交互式演示页面】
 * ============================================================================
 *
 * 这个页面通过 7 张交互式卡片，逐一演示 Kotlin Coroutines 在 KMP + CMP
 * （Kotlin Multiplatform + Compose Multiplatform）中的核心用法。
 *
 * 【Compose 中与协程配合的关键 API】
 * ┌─────────────────────────┬────────────────────────────────────────────────────┐
 * │ rememberCoroutineScope()│ 获取一个与当前 Composable 生命周期绑定的协程作用域。    │
 * │                         │ 当 Composable 离开界面（被移除）时，scope 自动取消。    │
 * ├─────────────────────────┼────────────────────────────────────────────────────┤
 * │ LaunchedEffect(key)     │ 在 Composable 进入组合时自动启动一个协程。             │
 * │                         │ key 变化时，旧协程取消，新协程启动。                  │
 * ├─────────────────────────┼────────────────────────────────────────────────────┤
 * │ collectAsState()        │ 将 Flow/StateFlow 转换成 Compose 的 State。          │
 * │                         │ Flow 发射新值时，Compose 自动重组 UI。                │
 * └─────────────────────────┴────────────────────────────────────────────────────┘
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoroutineDemoScreen() {
    // rememberCoroutineScope 获取一个与当前 Composable 绑定的协程作用域
    // 当这个 Screen 退出页面（离开组合）时，scope 会自动取消所有正在运行的子协程
    // 这是防止内存泄漏的关键机制
    val scope = rememberCoroutineScope()

    // LazyColumn 是 Compose 的虚拟列表，只渲染屏幕可见区域，适合长内容
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        // spacedBy 让每个 item 之间自动有 16dp 的间距，无需手动写 Spacer
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 每张卡片演示一个协程概念
        item { LaunchAndDelayCard(scope) }
        item { AsyncAwaitCard(scope) }
        item { ColdFlowCard(scope) }
        item { StateFlowCard() }
        item { WithContextCard(scope) }
        item { ExceptionHandlingCard(scope) }
        item { CancellationCard(scope) }
    }
}

/**
 * 卡片 1：基础启动与 delay
 *
 * 【概念说明】
 * - scope.launch { ... } 启动一个“ fire and forget ”协程（不等待结果）。
 * - delay() 是挂起函数：协程暂停，但线程不阻塞。
 * - 协程执行期间，UI 线程完全自由，可以响应用户点击、滚动等操作。
 */
@Composable
fun LaunchAndDelayCard(scope: CoroutineScope) {
    // 用于显示协程执行结果的状态
    var result by remember { mutableStateOf("点击按钮启动协程") }
    // 用于显示加载状态的状态
    var isLoading by remember { mutableStateOf(false) }

    DemoCard(title = "1. launch + delay — 基础挂起") {
        Text(
            text = "演示 scope.launch 启动协程，delay 挂起但不阻塞线程。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                // 启动一个新协程。协程代码在后台运行，不会卡死 UI
                scope.launch {
                    isLoading = true
                    result = "⏳ 协程已启动，等待 2 秒..."
                    delay(2000) // 挂起 2 秒，线程去做别的事
                    result = "✅ 协程完成！2 秒已过"
                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "执行中..." else "启动协程 (delay 2s)")
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 结果展示区
        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 卡片 2：async/await 并行任务
 *
 * 【概念说明】
 * - async 返回 Deferred<T>，代表一个“未来的结果”。
 * - 多个 async 可以并行执行，总耗时取决于最慢的那个任务。
 * - 适合同时发起多个独立网络请求，然后合并结果的场景。
 */
@Composable
fun AsyncAwaitCard(scope: CoroutineScope) {
    var result by remember { mutableStateOf("点击按钮并行执行两个任务") }
    var isLoading by remember { mutableStateOf(false) }

    DemoCard(title = "2. async/await — 并行分解") {
        Text(
            text = "同时启动两个模拟网络请求（1200ms + 800ms），总耗时约 1200ms。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    isLoading = true
                    result = "⏳ 两个任务并行执行中..."

                    // fetchTwoThingsInParallel 内部使用两个 async，它们是同时运行的
                    val (r1, r2) = fetchTwoThingsInParallel(scope)

                    result = "$r1\n$r2"
                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "请求中..." else "并行请求两个接口")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 卡片 3：Cold Flow（冷流）
 *
 * 【概念说明】
 * - Flow 是“冷”的：只有 collect 时才执行，每次 collect 都重新执行。
 * - 这里用 LaunchedEffect 启动一个协程来收集 Flow。
 * - 也可以用 scope.launch + collect，但 LaunchedEffect 更适合与 Composable 生命周期绑定。
 */
@Composable
fun ColdFlowCard(scope: CoroutineScope) {
    // 当前倒计时显示的值
    var currentValue by remember { mutableStateOf("") }
    // 是否正在倒计时的标志
    var isRunning by remember { mutableStateOf(false) }

    DemoCard(title = "3. Flow — 冷流倒计时") {
        Text(
            text = "Flow 是冷流：每次 collect 都会重新发射所有值。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (isRunning) return@Button
                isRunning = true
                currentValue = "⏳ 倒计时开始..."

                // 启动协程收集 Flow
                scope.launch {
                    // countdownFlow() 创建一个新的 Flow
                    // collect { ... } 开始收集，此时 flow { ... } 内的代码才真正执行
                    countdownFlow(start = 5, delayMs = 500).collect { value ->
                        currentValue = "🚀 倒计时: $value"
                    }
                    // collect 结束时（Flow 发射完所有值），执行到这里
                    currentValue = "✅ 倒计时结束"
                    isRunning = false
                }
            },
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRunning) "倒计时中..." else "开始 5→0 倒计时")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = currentValue,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 卡片 4：StateFlow（热流）
 *
 * 【概念说明】
 * - StateFlow 是热流：始终持有一个值，无论有没有人收集。
 * - 在 Compose 中，使用 .collectAsState() 可以直接将 StateFlow 转成 State。
 * - StateFlow 的值变化时，Compose 会自动重组，这是 KMP 中最常用的状态管理模式之一。
 * - 类比：StateFlow 像 Vuex/Redux 的 state，collectAsState 像 mapStateToProps。
 */
@Composable
fun StateFlowCard() {
    // 创建一个 MutableStateFlow，初始值为 0
    // remember { ... } 确保 Composable 重组时不会重新创建
    val counter = remember { createCounterStateFlow() }

    // collectAsState 将 StateFlow<Int> 转换成 Compose 的 State<Int>
    // 当 counter.value 改变时，Compose 会自动重组，UI 会更新
    val count by counter.collectAsState()

    DemoCard(title = "4. StateFlow + collectAsState — 响应式状态") {
        Text(
            text = "StateFlow 是热流，适合管理页面状态。点击按钮改变值，UI 自动刷新。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 显示当前计数
        Text(
            text = "当前计数: $count",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 操作按钮行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { counter.value-- },
                modifier = Modifier.weight(1f)
            ) {
                Text("−1")
            }
            Button(
                onClick = { counter.value++ },
                modifier = Modifier.weight(1f)
            ) {
                Text("+1")
            }
            Button(
                onClick = { counter.value = 0 },
                modifier = Modifier.weight(1f)
            ) {
                Text("重置")
            }
        }
    }
}

/**
 * 卡片 5：withContext 切换调度器
 *
 * 【概念说明】
 * - Compose UI 运行在主线程（Dispatchers.Main）。
 * - 耗时计算如果在主线程执行，会导致 UI 卡顿（掉帧）。
 * - withContext(Dispatchers.Default) 将计算切换到后台线程池。
 * - withContext 是 suspend 函数，不会阻塞线程，完成后自动恢复上下文。
 */
@Composable
fun WithContextCard(scope: CoroutineScope) {
    var result by remember { mutableStateOf("点击按钮执行耗时计算") }
    var isLoading by remember { mutableStateOf(false) }

    DemoCard(title = "5. withContext — 切换线程做计算") {
        Text(
            text = "将 CPU 密集型计算切换到 Dispatchers.Default，主线程保持流畅。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    isLoading = true
                    result = "⏳ 正在后台计算 1+2+...+2000000..."

                    // heavyComputation 内部使用 withContext(Dispatchers.Default)
                    // 计算在后台线程执行，这里的主线程可以正常响应 UI
                    val sum = heavyComputation()

                    result = "✅ 计算结果: $sum"
                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "计算中..." else "执行耗时计算")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 卡片 6：异常处理
 *
 * 【概念说明】
 * - async 的异常会封装在 Deferred 里，直到 await() 时才抛出。
 * - 因此 async + await 的组合非常适合用 try/catch 包裹。
 * - launch 的异常如果没有捕获，会向上传播导致 scope 取消（可能取消兄弟协程）。
 */
@Composable
fun ExceptionHandlingCard(scope: CoroutineScope) {
    var result by remember { mutableStateOf("点击按钮触发异常") }
    var isLoading by remember { mutableStateOf(false) }

    DemoCard(title = "6. try/catch — 协程异常处理") {
        Text(
            text = "async 的异常在 await() 时抛出，非常适合 try/catch 捕获。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    isLoading = true
                    result = "⏳ 执行可能出错的操作..."

                    // coroutineWithErrorHandling 内部会抛出异常，但已被 try/catch 捕获
                    result = coroutineWithErrorHandling(scope)

                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "执行中..." else "触发并捕获异常")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 卡片 7：协程取消
 *
 * 【概念说明】
 * - job.cancel() 发送取消信号，协程在挂起点（delay）检查信号并终止。
 * - 协程取消抛出 CancellationException，这是正常的，不需要 catch。
 * - 如果协程一直在做纯计算而不调用挂起函数，需要手动检查 isActive。
 */
@Composable
fun CancellationCard(scope: CoroutineScope) {
    var result by remember { mutableStateOf("启动一个长任务，可以随时取消") }
    var isRunning by remember { mutableStateOf(false) }
    // 用 Job 来保存当前运行的协程任务，这样才能在后续调用 cancel()
    var currentJob by remember { mutableStateOf<Job?>(null) }

    DemoCard(title = "7. Job.cancel() — 协程取消") {
        Text(
            text = "协程是协作式取消的：在 delay 等挂起点检查取消信号。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    // 先取消之前的任务（如果有）
                    currentJob?.cancel()
                    isRunning = true
                    result = "⏳ 长任务运行中（共 20 步）..."

                    // 启动新协程，并将返回的 Job 保存起来
                    currentJob = scope.launch {
                        val msg = cancellableLongTask(
                            scope = this, // 传入当前协程的 scope，用于检查 isActive
                            onProgress = { step ->
                                result = "⏳ 长任务运行中: $step / 20"
                            }
                        )
                        result = msg
                        isRunning = false
                    }
                },
                enabled = !isRunning,
                modifier = Modifier.weight(1f)
            ) {
                Text("启动长任务")
            }

            Button(
                onClick = {
                    // 发送取消信号
                    currentJob?.cancel()
                    // 注意：cancel 不会立即生效，协程会在下一个挂起点（delay）响应取消
                    result = "🛑 已发送取消信号..."
                },
                enabled = isRunning,
                modifier = Modifier.weight(1f)
            ) {
                Text("取消任务")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 通用演示卡片容器
 *
 * Card 是 Material3 的卡片组件，带有圆角、阴影和背景色。
 * 我们把每个概念演示都包裹在 Card 中，提供统一的视觉风格。
 *
 * @param title   卡片标题
 * @param content 卡片内容（Compose DSL）
 */
@Composable
fun DemoCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        // elevation 控制卡片的阴影高度，CardDefaults.elevatedCardElevation 提供标准的悬浮阴影
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 卡片标题
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 标题与内容之间的分隔线
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 调用者传入的具体内容
            content()
        }
    }
}
