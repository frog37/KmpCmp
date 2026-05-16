package com.example.kmpcmp.coroutines

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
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
// 说明：使用 `@OptIn(ExperimentalMaterial3Api::class)` 表示当前文件要使用
// Material3 库中被标注为实验性的 API（ExperimentalMaterial3Api）。
// Opt-in 意味着你知晓这些 API 可能不稳定、将来会改动或删除，
// 编译器不会再对使用这些实验性 API 报错，但你应承担相应的兼容性风险。
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoroutineDemoScreen(
    onPopBackStack: () -> Unit = {}
) {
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
        // 顶部返回按钮
        item {
            OutlinedButton(
                onClick = onPopBackStack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("← 返回")
            }
        }

        // 每张卡片演示一个协程概念
        item { LaunchAndDelayCard(scope) }
        item { AsyncAwaitCard(scope) }
        item { ColdFlowCard(scope) }
        item { StateFlowCard() }
        item { SharedAutoCountdownCard() }
        item { BrokenMutableStateCountdownCard() }
        item { WithContextCard(scope) }
        item { ExceptionHandlingCard(scope) }
        item { CancellationCard(scope) }
        item { ChannelWorkerCard(scope) }
        item { MainThreadChannelCard(scope) }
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
                // 如果已经在运行，立即返回：
                // `return@Button` 是带标签的返回，表示退出传给 `Button` 的 `onClick` lambda，
                // 而不是退出外层的 Composable 或函数。这样可以避免在任务运行时重复启动新的倒计时协程（防止并发重复触发）。
                if (isRunning) return@Button
                isRunning = true
                currentValue = "⏳ 倒计时开始..."

                // 启动协程收集 Flow
                scope.launch {
                    // countdownFlow() 创建一个新的 Flow
                    // 说明：`countdownFlow(start = 5, delayMs = 500)` 的含义是——
                    // 起始值为 5，每隔 500ms 发射一个递减的值（5,4,3,2,1,0），
                    // 发射到 0 后 Flow 完成并返回。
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
    // 说明：如果只是本 Composable 层面需要状态，也可以直接使用
    // `var count by remember { mutableStateOf(0) }`，按钮修改 `count` 同样会触发 UI 更新。
    // 区别要点：
    // - StateFlow (热流)：适合在多个协程或不同层（ViewModel / 业务层）之间共享状态，
    //   可在后台协程更新，使用 `collectAsState()` 将其桥接到 Compose；支持多个观察者。
    // - mutableStateOf (Compose State)：是 Compose 层面的可观察状态，仅在 UI 层生效，
    //   不适合作为跨协程/跨层的单一事实来源；从非主线程更新需注意线程安全。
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
 * 卡片 4b：StateFlow 跨组件共享 + 后台自动驱动
 *
 * 【核心对比：为什么 mutableStateOf 做不到？】
 *
 * 下面的 ❌ 错误尝试展示了如果你强行用 mutableStateOf 实现同样的效果，
 * 会在编译期或运行期遇到什么问题。
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │ ❌ 尝试 1：子组件直接访问父组件的 mutableStateOf 变量                          │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │ @Composable fun Parent() {                                                  │
 * │     var seconds by remember { mutableStateOf(30) }                          │
 * │     TimerDigitDisplayBroken()   // 想让子组件显示 seconds                     │
 * │ }                                                                           │
 * │ @Composable fun TimerDigitDisplayBroken() {                                 │
 * │     Text("$seconds")            // ❌ 编译报错：Unresolved reference 'seconds' │
 * │ }                                                                           │
 * │ 【原因】seconds 是 Parent 函数的局部变量，独立子 Composable 无权访问。         │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │ ❌ 尝试 2：用 `by` 委托后的值传参 —— 只能传"值"，不能传"可观察性"               │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │ @Composable fun Parent() {                                                  │
 * │     var seconds by remember { mutableStateOf(30) }  // seconds 的类型是 Int   │
 * │     TimerDigitDisplayWithValue(seconds)  // 传的是 Int，不是 MutableState     │
 * │ }                                                                           │
 * │ @Composable fun TimerDigitDisplayWithValue(seconds: Int) {                  │
 * │     Text("$seconds")  // ✅ 能编译，但只能显示传入时的快照                      │
 * │ }                                                                           │
 * │ 【问题】子组件拿到的是 Int 值，不是可观察对象。父组件后续修改 seconds，         │
 * │         不会自动触发这个深层子组件重组（除非父组件因其他原因重组并重新传参）。  │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │ ❌ 尝试 3：传 MutableState 对象本身 —— 能编译，但架构错误 + 线程风险            │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │ @Composable fun Parent() {                                                  │
 * │     val secondsState = remember { mutableStateOf(30) }                      │
 * │     scope.launch {                                                          │
 * │         while (secondsState.value > 0) {                                    │
 * │             delay(1000)                                                     │
 * │             secondsState.value--  // ⚠️ 运行时风险：后台协程修改 Compose State │
 * │         }                                                                   │
 * │     }                                                                       │
 * │     TimerDigitDisplayWithState(secondsState)                                │
 * │ }                                                                           │
 * │ @Composable fun TimerDigitDisplayWithState(state: MutableState<Int>) {      │
 * │     Text("${state.value}")                                                  │
 * │ }                                                                           │
 * │ 【问题】                                                                     │
 * │ 1. 线程安全：在非主线程修改 mutableStateOf，某些平台会抛出异常。               │
 * │ 2. API 污染：业务层子组件被迫依赖 Compose 内部类型 MutableState。              │
 * │ 3. 写权限泄漏：子组件拿到了 MutableState，可以意外修改状态。                   │
 * │ 4. 无法脱离 Compose：remember {} 只能在 Composable 中调用，ViewModel/业务层   │
 * │    无法持有和更新这个状态。                                                   │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * 【✅ StateFlow 的正确做法】
 * - StateFlow 是独立的热流对象，不绑定任何 Composable 的生命周期。
 * - 可以被后台协程安全更新（StateFlow.value 是线程安全的）。
 * - 任意子组件通过 collectAsState() 独立订阅，互不干扰。
 * - 可以在 ViewModel / 业务层创建和持有。
 *
 * 【本卡片演示】
 * - 一个后台协程每 1 秒自动减 1（模拟计时器）。
 * - 三个独立的子 Composable 同时观察同一个 StateFlow：
 *   大数字、进度条、状态文字各自刷新，互不影响。
 */
@Composable
fun SharedAutoCountdownCard() {
    // StateFlow 是独立对象，可以被多个 Composable 共享观察
    val timerFlow = remember { createAutoCountdownStateFlow(30) }
    val scope = rememberCoroutineScope()
    var isRunning by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    DemoCard(title = "4b. 跨组件共享状态 — mutableStateOf 做不到") {
        Text(
            text = "后台协程自动倒计时，三个独立子组件同时观察同一个 StateFlow。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 三个子组件各自 collectAsState，观察同一个 StateFlow
        TimerDigitDisplay(timerFlow = timerFlow)
        Spacer(modifier = Modifier.height(8.dp))
        TimerProgressBar(timerFlow = timerFlow, total = 30)
        Spacer(modifier = Modifier.height(8.dp))
        TimerStatusText(timerFlow = timerFlow)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    job?.cancel()
                    timerFlow.value = 30
                    isRunning = true
                    job = scope.launch {
                        while (timerFlow.value > 0) {
                            delay(1000)
                            timerFlow.value = (timerFlow.value - 1).coerceAtLeast(0)
                        }
                        isRunning = false
                    }
                },
                enabled = !isRunning,
                modifier = Modifier.weight(1f)
            ) {
                Text("启动倒计时")
            }
            Button(
                onClick = {
                    job?.cancel()
                    timerFlow.value = 30
                    isRunning = false
                },
                enabled = isRunning || timerFlow.value != 30,
                modifier = Modifier.weight(1f)
            ) {
                Text("重置")
            }
        }
    }
}

/**
 * 子组件 1：大数字显示
 * 独立的 Composable，通过 collectAsState 观察外部传入的 StateFlow
 */
@Composable
fun TimerDigitDisplay(timerFlow: StateFlow<Int>) {
    val seconds by timerFlow.collectAsState()
    Text(
        text = seconds.toString().padStart(2, '0'),
        style = MaterialTheme.typography.displayLarge,
        color = if (seconds <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
}

/**
 * 子组件 2：进度条
 * 独立的 Composable，同样观察同一个 StateFlow
 */
@Composable
fun TimerProgressBar(timerFlow: StateFlow<Int>, total: Int) {
    val seconds by timerFlow.collectAsState()
    val progress = seconds / total.toFloat()
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = if (seconds <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

/**
 * 子组件 3：状态文字
 * 独立的 Composable，同样观察同一个 StateFlow
 */
@Composable
fun TimerStatusText(timerFlow: StateFlow<Int>) {
    val seconds by timerFlow.collectAsState()
    val text = when {
        seconds == 30 -> "等待启动..."
        seconds == 0 -> "⏰ 时间到！"
        seconds <= 5 -> "⚠️ 即将结束"
        else -> "⏳ 倒计时进行中"
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
}

/**
 * ❌ 错误示范：强行用 mutableStateOf 实现跨组件共享 + 后台驱动
 *
 * 这段代码**能编译**，但存在以下致命问题：
 * 1. 子组件接口被 Compose 内部类型 `MutableState<Int>` 污染
 * 2. 后台协程直接持有 Compose State，生命周期和 UI 层耦合
 *   remember { mutableStateOf(30) } 只能在 Composable 内部 创建。这意味着：
 *
 *   - 倒计时协程必须运行在 rememberCoroutineScope() 里
 *   - 用户离开页面（Composable 离开组合）→ scope 取消 → 倒计时中断
 *   - 业务逻辑被"焊死"在 UI 层，无法在 ViewModel 中复用或独立测试
 *
 *   如果是 StateFlow，计时逻辑可以在 ViewModel 或 Service 层 独立运行，页面进出不影响它。
 *
 * 3. 子组件拿到了状态的"写权限"，可能意外修改
 *  * ┌─────────────────────────────────────────────────────────────────────────────┐
 *  * │ 【补充：MutableStateFlow vs StateFlow 的关系】                                │
 *  * ├─────────────────────────────────────────────────────────────────────────────┤
 *  * │ 1. createAutoCountdownStateFlow() 返回的是 MutableStateFlow<Int>（可读可写）。│
 *  * │    父组件中 val timerFlow = ... 的类型推断结果就是 MutableStateFlow，所以      │
 *  * │    父组件里写 timerFlow.value = 30 能编译通过。                               │
 *  * │                                                                             │
 *  * │ 2. 传给子组件时，参数类型声明为 StateFlow<Int>（只读接口）。                   │
 *  * │    MutableStateFlow 继承自 StateFlow，所以可以安全地上转型传入。               │
 *  * │    但子组件看到的只有 StateFlow 的只读 API，没有 setter，                      │
 *  * │    因此 timerFlow.value = ... 在子组件中会编译报错。                           │
 *  * │                                                                             │
 *  * │ 3. 类比：MutableStateFlow / StateFlow 的关系 = MutableList / List 的关系。     │
 *  * │    父组件拿着 MutableList（能 add/remove），传给子组件时收窄为 List（只读），   │
 *  * │    子组件就只能读不能写。                                                     │
 *  * │                                                                             │
 *  * │ 4. 如果故意把子组件参数写成 MutableStateFlow<Int>，技术上子组件也能改，         │
 *  * │    但这就破坏了"单向数据流"的架构原则，属于错误用法。                           │
 *  * └─────────────────────────────────────────────────────────────────────────────┘
 *  
 * 4. 无法在 ViewModel/业务层创建，因为 remember {} 只能在 Composable 中调用
 *
 * 对比 StateFlow 版本：
 * - StateFlow：子组件接收 `StateFlow<Int>`，自己决定何时 `collectAsState()`
 */
 // 说明：使用 `@Suppress("unused")` 可抑制编译器或 IDE 对“未使用符号”的警告。
 // 该注解常用于示例/演示函数或跨平台代码，函数可能不会在所有构建变体中被直接引用，
 // 为避免产生噪音（例如提示或警告），在故意保留未被引用的示例函数上添加此注解。
 @Suppress("unused")
@Composable
fun BrokenMutableStateCountdownCard() {
    val secondsState = remember { mutableStateOf(30) }
    val scope = rememberCoroutineScope()
    var isRunning by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    DemoCard(title = "❌ mutableStateOf 强行改写版（仅对比）") {
        // 必须把 MutableState 对象本身传给每个子组件
        BrokenTimerDigitDisplay(state = secondsState)
        Spacer(modifier = Modifier.height(8.dp))
        BrokenTimerProgressBar(state = secondsState, total = 30)
        Spacer(modifier = Modifier.height(8.dp))
        BrokenTimerStatusText(state = secondsState)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    job?.cancel()
                    secondsState.value = 30
                    isRunning = true
                    job = scope.launch {
                        while (secondsState.value > 0) {
                            delay(1000)
                            secondsState.value--
                        }
                        isRunning = false
                    }
                },
                enabled = !isRunning,
                modifier = Modifier.weight(1f)
            ) {
                Text("启动倒计时")
            }
            Button(
                onClick = {
                    job?.cancel()
                    secondsState.value = 30
                    isRunning = false
                },
                enabled = isRunning || secondsState.value != 30,
                modifier = Modifier.weight(1f)
            ) {
                Text("重置")
            }
        }
    }
}

@Suppress("unused")
@Composable
fun BrokenTimerDigitDisplay(state: MutableState<Int>) {
    val seconds = state.value
    Text(
        text = seconds.toString().padStart(2, '0'),
        style = MaterialTheme.typography.displayLarge,
        color = if (seconds <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
    // ❌ 问题：这个组件拿到了 MutableState，可以写 state.value = 999 破坏状态
}

@Suppress("unused")
@Composable
fun BrokenTimerProgressBar(state: MutableState<Int>, total: Int) {
    val seconds = state.value
    val progress = seconds / total.toFloat()
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = if (seconds <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

@Suppress("unused")
@Composable
fun BrokenTimerStatusText(state: MutableState<Int>) {
    val seconds = state.value
    val text = when {
        seconds == 30 -> "等待启动..."
        seconds == 0 -> "⏰ 时间到！"
        seconds <= 5 -> "⚠️ 即将结束"
        else -> "⏳ 倒计时进行中"
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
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
                    result = coroutineWithErrorHandling()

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
                    // 作用：防止用户快速连续点击"启动"按钮时产生多个并行长任务。
                    // 每次点击都会取消旧任务（如果它还在运行），然后启动一个新的，
                    // 保证同一时刻只有一个长任务在执行。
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
 * 卡片 8：Channel — 跨平台的"消息队列"
 *
 * 【概念说明】
 * - Channel 是 Kotlin Coroutines 提供的跨平台"消息队列"。
 * - 它是 Android Handler/Looper 机制的完美跨平台替代方案。
 * - channel.send(msg) 投递消息，for (msg in channel) 接收并处理消息。
 * - for (msg in channel) 会在 Channel 为空时挂起协程等待，不阻塞线程。
 * - Channel 关闭时，for 循环自动结束。
 *
 * 【与 Android Handler/Looper 的对应关系】
 * ┌────────────────────────┬────────────────────────────────────────────┐
 * │ Channel                │ MessageQueue + Handler                     │
 * │ channel.send(msg)      │ handler.sendMessage(msg)                   │
 * │ for (msg in channel)   │ while(true) { msg = looper.queue.next() }  │
 * │ Channel.BUFFERED       │ MessageQueue 容量                          │
 * │ launch(Default)        │ HandlerThread（带 Looper 的后台线程）       │
 * │ withContext(Main)      │ 通过主线程 Handler 回传结果到 UI            │
 * └────────────────────────┴────────────────────────────────────────────┘
 */
@Composable
fun ChannelWorkerCard(scope: CoroutineScope) {
    // 状态：当前处理状态、待处理数量、已投递的任务 ID 计数器
    var status by remember { mutableStateOf("点击按钮向后台工作队列投递任务") }
    var pendingCount by remember { mutableStateOf(0) }
    var taskId by remember { mutableStateOf(0) }

    // 创建后台工作队列，只初始化一次
    val channel = remember {
        startBackgroundWorker(scope) { newStatus ->
            status = newStatus
            if (newStatus.startsWith("✅")) pendingCount--
        }
    }

    // 页面销毁时关闭 Channel（虽然 scope 取消也会结束循环，但显式关闭更优雅）
    DisposableEffect(Unit) {
        onDispose { channel.close() }
    }

    DemoCard(title = "8. Channel — 跨平台消息队列（Handler/Looper 替代方案）") {
        Text(
            text = "Channel 是 KMP 中的\"消息队列\"：后台协程按顺序处理投递的任务。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 待处理任务数量
        Text(
            text = "📦 待处理任务: $pendingCount",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 当前处理状态
        Text(
            text = status,
            style = MaterialTheme.typography.bodyLarge,
            // 根据状态前缀动态选择颜色：
            // - "✅"（完成）→ 使用主题主色 primary（通常是比较醒目的强调色，如蓝色），让用户一眼看到"完成了"
            // - 其他（如"⏳ 后台处理中"）→ 使用 onSurfaceVariant（通常是较柔和的灰色），表示"进行中，尚未完成"
            // MaterialTheme.colorScheme 是 Material Design 3 的颜色系统，自动适配明暗主题
            color = if (status.startsWith("✅"))
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    taskId++
                    pendingCount++
                    // send() 是挂起函数，需要在协程中调用
                    // 发送 WorkerMessage 对象，包含消息类型和任务名称
                    // 等价于 Handler 的：Message.obtain().apply { what = MSG_START_TASK; obj = "任务#1" }
                    scope.launch {
                        channel.send(WorkerMessage(WorkerMsgType.START_TASK, "任务#$taskId"))
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("📤 投递任务")
            }
        }
    }
}

/**
 * 卡片 8b：主线程 Channel（mainHandler 的协程等价物）
 *
 * 【概念说明】
 * - 卡片 8 展示了后台 Channel（后台 HandlerThread 的等价物）。
 * - 本卡片展示主线程 Channel（主线程 Handler 的等价物）。
 *
 * 在 Android Handler 中：
 * - 后台 HandlerThread 处理耗时任务
 * - 主线程 Handler 接收结果并更新 UI
 *
 * 对应到协程中：
 * - 后台协程（Dispatchers.Default）处理耗时任务
 * - 主线程 Channel（Dispatchers.Main 上的 for 循环）接收消息更新 UI
 *
 * 【两种回传主线程的方式对比】
 * ┌─────────────────────────┬─────────────────────────────────────────────┐
 * │ withContext(Main)       │ 简单直接，单个后台协程偶尔回传结果时使用。        │
 * │                         │ 不需要创建额外的 Channel。                      │
 * ├─────────────────────────┼─────────────────────────────────────────────┤
 * │ 主线程 Channel          │ 多个后台协程共用同一条汇报通道时使用。            │
 * │                         │ 消息可排队、可去重，架构更清晰。                  │
 * └─────────────────────────┴─────────────────────────────────────────────┘
 *
 * 【trySend() 的使用场景】
 * - trySend() 是普通函数，不需要协程，适合在普通函数或回调中发送消息。
 * - 如果 Channel 有空间 → 立即放入队列，返回 success。
 * - 如果 Channel 已满 → 立即返回 failure，不会阻塞或挂起。
 * - 注意：trySend() 只是把消息放入队列，主线程稍后异步处理，不是同步执行。
 */
@Composable
fun MainThreadChannelCard(scope: CoroutineScope) {
    var result by remember { mutableStateOf("点击按钮启动后台任务") }
    var isRunning by remember { mutableStateOf(false) }

    // 创建主线程 Channel，只初始化一次
    val mainChannel = remember {
        createMainThreadChannel(scope) { msg ->
            result = msg
            if (msg.startsWith("✅")) isRunning = false
        }
    }

    // 页面销毁时关闭 Channel
    DisposableEffect(Unit) {
        onDispose { mainChannel.close() }
    }

    DemoCard(title = "8b. 主线程 Channel — mainHandler 的协程等价物") {
        Text(
            text = "后台协程通过主线程 Channel 回传结果，等价于 Android 的 mainHandler.sendMessage()。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge,
            // 根据状态前缀动态选择颜色
            color = if (result.startsWith("✅"))
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                isRunning = true
                result = "⏳ 后台任务运行中..."

                // 启动后台协程
                scope.launch(Dispatchers.Default) {
                    // 模拟耗时处理
                    delay(2000)
                    // 通过主线程 Channel 回传结果
                    // trySend() 是普通函数，不需要协程，立即将消息放入主线程 Channel 的队列
                    // 主线程的 for (msg in channel) 循环会在之后的 UI 帧异步处理
                    // 等价于 Android Handler：mainHandler.sendMessage(msg)
                    mainChannel.trySend("✅ 任务完成，耗时 2 秒")
                }
            },
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRunning) "执行中..." else "启动后台任务")
        }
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
