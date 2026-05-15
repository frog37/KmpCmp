package com.example.kmpcmp.coroutines

import kotlinx.coroutines.*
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
    for (i in 1..2_000_000) {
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
 */
suspend fun coroutineWithErrorHandling(scope: CoroutineScope): String {
    return try {
        scope.async {
            delay(400)
            // 模拟一个业务错误
            throw IllegalStateException("模拟网络 500 错误")
        }.await()
    } catch (e: Exception) {
        // 捕获异常，返回友好提示而不是崩溃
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
