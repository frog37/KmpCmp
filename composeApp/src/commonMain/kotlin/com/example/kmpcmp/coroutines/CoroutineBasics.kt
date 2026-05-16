package com.example.kmpcmp.coroutines

// Coroutines 文档见: docs/coroutines-overview.md（包含各平台实现与注意事项）

import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

/**
 * ============================================================================
 * 【Kotlin Coroutines 核心概念讲解】
 * ============================================================================
 *
 * 协程（Coroutine）是 Kotlin 语言级别的轻量级并发解决方案。
 * 它不是操作系统线程，而是由 Kotlin 运行时管理的“可挂起计算”。
 *
 * 【为什么需要协程？】
 * 1. 传统回调地狱：异步操作层层嵌套，代码难以阅读和维护
 * 2. 线程资源昂贵：一个 Android 应用通常只能创建几十个线程，但可以运行上万个协程
 * 3. 协程让异步代码看起来像同步代码：用顺序的逻辑写出非阻塞的程序
 *
 * 【核心组件】
 * ┌─────────────────┬─────────────────────────────────────────────────────────┐
 * │ CoroutineScope  │ 协程作用域，所有协程都必须在某个 Scope 内启动。它管理协程的生命周期。│
 * │ Job             │ 协程的任务句柄，表示一个正在执行或已完成的任务，可取消、可等待。    │
 * │ Deferred<T>     │ 带有返回值的 Job，类似 Future/Promise，通过 await() 获取结果。    │
 * │ Dispatchers     │ 调度器，决定协程在哪个线程/线程池上执行。                         │
 * │ suspend         │ 挂起函数标记，表示该函数可以挂起（不阻塞线程）并在稍后恢复。       │
 * └─────────────────┴─────────────────────────────────────────────────────────┘
 *
 * 【调度器 Dispatchers 详解】
 * ┌──────────────────────┬──────────────────────────────────────────────────┐
 * │ Dispatchers.Main     │ 主线程（UI 线程），用于更新 UI。在 JS 平台等同于 Default。   │
 * │ Dispatchers.Default  │ 适用于 CPU 密集型任务，线程数 = CPU 核心数（至少为 2）。      │
 * │ Dispatchers.Unconfined│ 不限制，在调用者线程启动，遇到第一个挂起点后可能切换线程。    │
 * └──────────────────────┴──────────────────────────────────────────────────┘
 */

/**
 * 模拟一个网络请求或耗时操作
 *
 * 【suspend 关键字的意义】
 * - suspend 表示“挂起”，而不是“阻塞”。
 * - 当协程执行到 `delay(1000)` 时，它会从当前线程“脱离”，让出线程去执行其他任务。
 * - 1000ms 后，协程从线程池中找一个可用线程恢复执行。
 * - 整个过程没有阻塞任何线程！
 *
 * 【delay vs Thread.sleep】
 * - delay：挂起当前协程，线程继续干活 → 高效
 * - Thread.sleep：阻塞整个线程，期间线程啥也干不了 → 低效
 *
 * @param name  任务名称，用于日志和返回信息
 * @param delayMs 模拟的耗时（毫秒）
 * @return 模拟的请求结果字符串
 */
suspend fun simulateNetworkRequest(name: String, delayMs: Long): String {
    // delay 是一个挂起函数：协程在这里暂停，但线程不阻塞
    delay(delayMs)
    return "✅ [$name] 请求完成，耗时 ${delayMs}ms"
}

/**
 * 演示 async/await：并行执行多个异步任务
 *
 * 【async 的本质】
 * - async { ... } 启动一个新的协程，立即开始执行，并返回一个 Deferred<T>。
 * - Deferred = Job + 结果。你可以把它想象成一个“未来的结果容器”。
 * - await() 会挂起当前协程，直到结果准备好。如果结果已准备好，立即返回。
 *
 * 【并行 vs 串行】
 * - 串行：task1.await() → task2.await() → 总耗时 = task1 + task2
 * - 并行：先启动两个 async，再分别 await() → 总耗时 ≈ max(task1, task2)
 *
 * 【注意】
 * - async 需要在一个 CoroutineScope 上调用，因此这里接收 scope 参数。
 * - 两个 async 块是同时执行的，因为它们被连续启动，没有等待。
 */
suspend fun fetchTwoThingsInParallel(scope: CoroutineScope): Pair<String, String> {
    // 启动第一个异步任务，它立即在一个后台线程上开始执行
    val deferred1: Deferred<String> = scope.async {
        simulateNetworkRequest("任务A", 1200)
    }

    // 启动第二个异步任务，它也立即开始执行
    // 此时 deferred1 和 deferred2 是并行运行的
    val deferred2: Deferred<String> = scope.async {
        simulateNetworkRequest("任务B", 800)
    }

    // await() 挂起当前协程，等待两个结果都返回
    // 因为两个任务已经并行启动，这里总耗时约 1200ms（较慢的任务A）
    val result1 = deferred1.await()
    val result2 = deferred2.await()

    return result1 to result2
}

/**
 * 创建一个“冷流” Flow：倒计时发射器
 *
 * 【什么是 Flow？】
 * - Flow 是 Kotlin 协程提供的“异步响应式数据流”。
 * - 类似 RxJava 的 Observable、Java 8 Stream、或者 JavaScript 的 AsyncGenerator。
 *
 * 【Cold Flow（冷流）的特点】
 * - 惰性（Lazy）：只有调用 collect() 时，flow { ... } 内部的代码才会执行。
 * - 每次 collect() 都会重新执行整个 flow 块，重新发射所有值。
 * - 类比：像水龙头，有人接水（collect）才放水（emit）。
 *
 * 【emit 与 collect】
 * - emit(value)：生产者发送一个值到流中。
 * - collect { value -> ... }：消费者接收值并处理。
 */
fun countdownFlow(start: Int = 5, delayMs: Long = 600): Flow<Int> = flow {
    // 这个 lambda 只有在 collect() 被调用时才会执行
    for (i in start downTo 1) {
        emit(i)         // 发射当前数值到流中
        delay(delayMs)  // 非阻塞等待，制造“逐秒倒计时”效果
    }
    emit(0) // 发射 0 表示倒计时结束
}

/**
 * 演示 withContext：安全地切换协程上下文
 *
 * 【为什么需要 withContext？】
 * - 在 Compose 中，UI 代码运行在主线程（Dispatchers.Main）。
 * - 如果直接在主线程做大量计算（如循环 100 万次），UI 会卡顿（掉帧）。
 * - withContext(Dispatchers.Default) 将计算任务切换到后台线程池，完成后自动切回主线程。
 *
 * 【withContext 的工作原理】
 * - 进入 withContext 块时，协程上下文临时切换为指定的调度器。
 * - 块内的代码在新的调度器上执行。
 * - 块执行完毕后，自动恢复为原来的上下文（通常是 Main）。
 * - withContext 是 suspend 函数，可以在不阻塞线程的情况下等待结果。
 */
suspend fun heavyComputation(): Int = withContext(Dispatchers.Default) {
    // 这段代码在 Dispatchers.Default 的线程池中执行
    // 不会阻塞主线程，因此 UI 保持流畅
    var sum = 0L
    for (i in 1..2_000_0000000) {
        sum += i
    }
    sum.toInt()
}

/**
 * 演示协程中的异常处理机制
 *
 * 【协程异常传播规则】
 * - launch 启动的协程，如果内部抛出未捕获异常，会向上传播，可能导致整个 scope 取消。
 * - async 启动的协程，异常会封装在 Deferred 中，直到调用 await() 时才会抛出。
 * - 因此 async 的异常更容易用 try/catch 捕获。
 *
 * 【SupervisorJob】
 * - 普通 Job 遵循“一个子协程失败，全部取消”的原则。
 * - SupervisorJob 遵循“子协程失败不影响兄弟协程”的原则。
 * - 在 ViewModel 中，viewModelScope 默认使用 SupervisorJob，因此一个网络请求失败不会导致其他请求被取消。
 *
 * 【为什么这里用 coroutineScope { } 而不是 scope.async？】
 * - coroutineScope { } 会创建一个新的子作用域，异常被限制在这个子域内。
 * - 在 Compose Desktop (macOS) 上，直接在 rememberCoroutineScope() 的 scope 上启动 async
 *   并抛出异常，会与 Swing EDT + macOS RunLoop 发生交互死锁，导致整个应用卡住。
 * - coroutineScope { async { }.await() } 这种写法更加安全，也符合结构化并发原则。
 *
 * 【为什么不把外层 scope 传进来，替代内部的 coroutineScope？】
 * 1. 异常隔离被破坏：
 *    - 如果函数签名为 coroutineWithErrorHandling(scope: CoroutineScope)，
 *      内部用 scope.async { }.await()，异常会直接向上传播到外层的 scope。
 *    - 外层 scope（如 rememberCoroutineScope()）一旦被取消，
 *      该 scope 下所有正在运行的协程（包括其他卡片的任务）都会被连带取消。
 * 2. 失去结构化并发的安全边界：
 *    - coroutineScope { } 表示"这个任务是独立的子域，内部异常自己处理，不影响外界"。
 *    - 传 scope 进去则变成"我的异常直接抛给外层 scope 去处理"，破坏了封装。
 * 3. 何时可以传 scope：
 *    - 只有当 coroutineWithErrorHandling 真的需要和外层 scope 同生共死时才传，
 *      例如一组并行下载任务，其中一个失败整个组都应该取消。
 *    - 但本例是一个独立的错误演示，用 coroutineScope { } 隔离异常才是正确做法。
 *
 * 【CancellationException 的特殊处理】
 * - CancellationException 是协程取消时抛出的特殊异常，代表协程被正常取消，不是错误。
 * - Kotlin 协程规范要求 CancellationException 必须重新抛出（throw e），不能被 catch 吞掉。
 * - 如果吞掉 CancellationException，会导致协程状态异常，可能引发内存泄漏或不可预期行为。
 */
suspend fun coroutineWithErrorHandling(): String {
    return try {
        // coroutineScope { } 创建结构化子作用域，async 的异常被封装在 Deferred 里
        coroutineScope {
            val deferred = async {
                delay(400)
                // 模拟一个业务错误
                throw IllegalStateException("模拟网络 500 错误")
            }
            // await() 时，Deferred 中封装的异常才会被重新抛出
            deferred.await()
        }
    } catch (e: CancellationException) {
        // 【必须重新抛出】CancellationException 代表协程被取消，不是真正的错误
        // 如果吞掉它，协程框架会认为协程仍在运行，可能导致状态不一致
        throw e
    } catch (e: Exception) {
        // 捕获业务异常，返回友好提示而不是崩溃
        "⚠️ 捕获到异常: ${e::class.simpleName} - ${e.message}"
    }
}

/**
 * 演示协程的取消机制（协作式取消）
 *
 * 【协程取消的本质】
 * - 调用 job.cancel() 并不会强制停止线程，而是给协程发送一个“取消信号”。
 * - 协程需要在挂起点（如 delay, withContext, yield）检查取消状态。
 * - 如果协程一直做纯 CPU 计算而不调用挂起函数，它不会自动响应取消。
 * - 因此需要在计算循环中手动检查 isActive。
 *
 * 【isActive 的作用】
 * - isActive 是 CoroutineScope 的一个属性。
 * - 当协程被取消时，isActive 变为 false。
 * - 在循环中检查 isActive 可以让协程“优雅地”提前退出。
 */
suspend fun cancellableLongTask(scope: CoroutineScope, onProgress: (Int) -> Unit): String {
    // 注意：这里接收 scope 是为了读取 scope.isActive
    var count = 0
    while (count < 20 && scope.isActive) {
        // delay 是一个挂起点：协程在这里检查取消信号
        // 如果已经被取消，delay 会抛出 CancellationException，协程终止
        delay(300)
        count++
        onProgress(count)
    }
    return if (scope.isActive) {
        "✅ 长任务正常完成，执行了 $count 步"
    } else {
        "❌ 长任务在 $count 步时被取消"
    }
}

/**
 * 创建一个 MutableStateFlow 并演示 StateFlow 的特性
 *
 * 【StateFlow vs 普通 Flow】
 * - StateFlow 是“热流”（Hot Stream）：无论有没有收集者，它都持有最新值。
 * - StateFlow 必须有一个初始值，且永远不会结束（complete）。
 * - 在 Compose 中，StateFlow 可以通过 collectAsState() 直接转成 State，非常适合做 UI 状态管理。
 *
 * 【SharedFlow vs StateFlow】
 * - StateFlow 是 SharedFlow 的一种特化，它只保留“最新的 1 个值”。
 * - SharedFlow 可以配置 replay（给新订阅者重放几个历史值）和 buffer（缓存）。
 * - StateFlow 适合表示“状态”（如计数器、页面数据）。
 * - SharedFlow 适合表示“事件”（如 Toast 提示、页面跳转信号）。
 */
fun createCounterStateFlow(): MutableStateFlow<Int> {
    return MutableStateFlow(0)
}

/**
 * 创建一个由后台协程自动驱动的倒计时 StateFlow
 *
 * 【为什么这个场景 mutableStateOf 做不到？】
 * - mutableStateOf 是 Compose 层面的本地状态，只能定义在单个 Composable 内部。
 * - 如果两个独立的子组件需要观察同一份状态，用 mutableStateOf 需要把状态提升到共同的父组件，
 *   再通过参数层层传递，且后台协程更新时还要持有状态的引用，既不自然也不安全。
 * - StateFlow 是独立的热流对象，可以被多个 Composable 同时 collectAsState()，
 *   也能被后台协程安全地更新，是真正的跨层单一事实来源。
 */
fun createAutoCountdownStateFlow(start: Int = 30): MutableStateFlow<Int> {
    return MutableStateFlow(start)
}

/**
 * ============================================================================
 * 【Channel：跨平台的"消息队列"】
 * ============================================================================
 *
 * 在 Android 开发中，Handler + Looper + MessageQueue 是实现后台线程消息队列的经典方案。
 * 但在 KMP（Kotlin Multiplatform）项目中，Handler/Looper 是 Android 专属 API，
 * 无法在 iOS、Desktop、Web 等平台使用。
 *
 * Kotlin Coroutines 提供的 Channel 是完美的跨平台替代方案：
 *
 * 【Channel vs Handler/Looper 概念映射】
 * ┌─────────────────────────┬─────────────────────────────────────────────┐
 * │ Channel                 │ MessageQueue（消息队列）                      │
 * │ channel.send(msg)       │ handler.sendMessage(msg)                    │
 * │ channel.receive()       │ looper 轮询分发 + handler.handleMessage     │
 * │ for (msg in channel)    │ while(true) { msg = queue.next(); ... }     │
 * │ Channel.BUFFERED        │ MessageQueue 的容量限制                      │
 * │ launch(Dispatchers.XX)  │ 创建带 Looper 的线程（HandlerThread）        │
 * │ withContext(Main)       │ 通过主线程 Handler 回传结果到 UI              │
 * └─────────────────────────┴─────────────────────────────────────────────┘
 *
 * 【Channel 的优势】
 * - 跨平台：一套代码跑在 Android、iOS、Desktop、Web 上
 * - 类型安全：Channel 的类型参数限制只能发送特定类型的消息，编译期检查
 * - 挂起而非阻塞：channel.receive() 是挂起函数，不会阻塞线程
 * - 结构化并发：Channel 和 worker 协程的生命周期由 CoroutineScope 管理
 */

/**
 * 消息类型枚举，对应 Android Handler 中的 msg.what（消息标识）
 *
 * 在 Handler 时代，我们用 Int 常量（如 MSG_UPDATE_UI = 1）标识消息类型，
 * 容易传错数字、遗漏分支。Kotlin 的枚举提供了编译期类型安全。
 */
enum class WorkerMsgType {
    START_TASK   // 开始处理一个新任务
}

/**
 * 消息数据类，对应 Android 的 Message 对象
 *
 * 在 Handler 时代，数据通过 msg.obj 传递，类型是 Any，需要手动装箱拆箱和类型转换。
 * Kotlin 的 data class 让每条消息自带类型化的数据字段，安全且清晰。
 *
 * @param type 消息类型，用 when(msg.type) 分发处理（等价于 Handler 的 when(msg.what)）
 * @param data 携带的数据，类型是 String，对应 Handler 的 msg.obj
 */
data class WorkerMessage(
    val type: WorkerMsgType,
    val data: String = ""
)

/**
 * 启动一个后台工作队列（Channel 版 HandlerThread）
 *
 * 创建一个 Channel 作为消息队列，并启动一个后台协程不断从 Channel 中接收任务
 * 并按顺序处理。处理过程中的状态变化通过回调通知调用方。
 *
 * 与 Handler 版本的 when(msg.what) 对应：
 * - Handler：用 Int 常量标识消息类型，msg.what 判断分支
 * - Channel：用枚举 WorkerMsgType 标识消息类型，when(msg.type) 判断分支
 * - 优势：枚举是类型安全的，编译器会检查是否覆盖所有分支，无法传错消息类型
 *
 * @param scope    协程作用域，用于启动后台 worker 协程
 * @param onStatus 状态回调函数，格式：(String) -> Unit
 *                  表示"接收一个 String 参数，返回 Unit（无返回值）"的函数类型。
 *                  当后台 worker 处理任务状态发生变化时，这个回调会被调用，
 *                  调用方在回调里更新 UI 状态（如显示"处理中"或"完成"）。
 *                  回调已经在主线程（Dispatchers.Main）上执行，可以直接安全地操作 Compose State。
 * @return 返回一个 Channel，调用方通过 send() 向队列投递任务
 */
fun startBackgroundWorker(
    scope: CoroutineScope,
    onStatus: (String) -> Unit
): Channel<WorkerMessage> {
    // 创建一个带缓冲的 Channel，类型为 WorkerMessage
    // 相当于一个有容量限制的 MessageQueue，但只能放入 WorkerMessage 类型的消息
    val channel = Channel<WorkerMessage>(capacity = Channel.BUFFERED)

    // 在后台线程启动 worker 协程，不断从 Channel 接收并处理任务
    // Dispatchers 是 Kotlin 协程的调度器，决定协程在哪个线程/线程池上执行：
    // - Dispatchers.Main：主线程（UI 线程），用于更新 UI。在 JS 平台等同于 Default。
    // - Dispatchers.Default：适用于 CPU 密集型任务，线程数 = CPU 核心数（至少为 2）。
    // - Dispatchers.IO：适用于 IO 密集型任务（如网络请求、文件读写），线程数更多。
    // - Dispatchers.Unconfined：不限制，在调用者线程启动，遇到第一个挂起点后可能切换线程。
    // 这里用 Default 是因为 worker 做的是计算密集型处理（模拟耗时计算）。
    scope.launch(Dispatchers.Default) {
        // for (msg in channel) 是挂起循环：
        // - 当 Channel 为空时，协程挂起等待，不阻塞线程
        // - 当有新消息到来时，协程恢复，处理任务
        // - 当 Channel 被关闭时，循环自动结束
        for (msg in channel) {
            // when(msg.type) 等价于 Android Handler 的 when(msg.what)
            // 根据消息类型分发给不同的处理逻辑
            when (msg.type) {
                WorkerMsgType.START_TASK -> {
                    val taskName = msg.data

                    // 通知主线程：开始处理
                    // withContext 是挂起函数，临时切换协程的执行上下文（线程）。
                    // Dispatchers.Main 表示"切换到主线程（UI 线程）"。
                    // 为什么必须切回主线程？因为 onStatus 回调里会修改 Compose 的 mutableStateOf，
                    // 而 Compose 的状态更新必须在主线程上执行，否则会崩溃（和 Android 的"只能在主线程更新 UI"一个道理）。
                    // withContext 块执行完毕后，协程会自动恢复回原来的上下文（Dispatchers.Default），
                    // 继续执行后面的 delay(1500)，整个过程不会阻塞任何线程。
                    withContext(Dispatchers.Main) {
                        onStatus("⏳ 后台处理中: $taskName")
                    }

                    // 模拟耗时处理（在后台线程执行，不卡 UI）
                    delay(1500)

                    // 通知主线程：处理完成
                    // 再次切回主线程调用 onStatus，显示"✅ 完成"
                    withContext(Dispatchers.Main) {
                        onStatus("✅ 完成: $taskName")
                    }
                }
            }
        }
    }

    return channel
}

/**
 * 创建一个绑定到主线程的 Channel（等价于 Android 的 mainHandler）
 *
 * 【为什么需要主线程 Channel？】
 * 在 Android Handler 时代，我们有两种 Handler：
 * - 后台 Handler：绑定后台线程 Looper，处理耗时任务
 * - 主线程 Handler：绑定主线程 Looper，更新 UI
 *
 * 对应到协程中：
 * - 后台 Channel：startBackgroundWorker() 中的 Channel（后台协程接收处理）
 * - 主线程 Channel：本函数创建的 Channel（主线程协程接收处理）
 *
 * 【trySend() vs send() 对比】
 * ┌──────────────────────┬──────────────────────────────────────────────────┐
 * │ channel.send()       │ 挂起函数，必须在协程中调用。如果 Channel 已满，     │
 * │                      │ 协程挂起等待，不阻塞线程。                         │
 * ├──────────────────────┼──────────────────────────────────────────────────┤
 * │ channel.trySend()    │ 普通函数，不需要协程。如果 Channel 有空间，立即     │
 * │                      │ 放入队列返回 success；如果已满，立即返回 failure。   │
 * │                      │ 不会阻塞，也不会挂起。                              │
 * └──────────────────────┴──────────────────────────────────────────────────┘
 *
 * 【重要注意】trySend() 不是"阻塞直到处理完"，而是"非阻塞地放入队列"。
 * 消息入队后，主线程的 for (msg in channel) 循环会在之后的某个 UI 帧异步处理。
 * 这和 Handler.sendMessage() 行为完全一致——消息入队后，handleMessage 稍后异步执行。
 *
 * @param scope     协程作用域，用于启动主线程接收协程
 * @param onMessage 消息回调，在主线程上被调用，可以直接安全地操作 Compose State
 * @return 返回一个 Channel，调用方通过 trySend() 向主线程队列投递消息
 */
fun createMainThreadChannel(
    scope: CoroutineScope,
    onMessage: (String) -> Unit
): Channel<String> {
    val channel = Channel<String>(capacity = Channel.BUFFERED)

    // 在主线程上启动协程接收消息（等价于 mainHandler.handleMessage）
    scope.launch(Dispatchers.Main) {
        for (msg in channel) {
            onMessage(msg)
        }
    }

    return channel
}
