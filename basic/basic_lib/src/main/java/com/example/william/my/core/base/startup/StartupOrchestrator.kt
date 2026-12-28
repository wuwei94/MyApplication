package com.example.william.my.core.base.startup

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 首屏内容布局门控启动编排器
 *
 * 负责「5s 超时」与「首屏 Layout-Ready」竞速，并按阶段放行延后门控任务：
 * - [StartupGateStage.WAITING]：任务排队等待，不提前占用 CPU/IO 与首屏争抢资源；
 * - [StartupGateStage.TIMED_OUT]：仅放行 `allowTimeout = true` 的必要延后任务；
 * - [StartupGateStage.CONTENT_LAID_OUT]：首屏已布局完成（或显式 `releaseWithoutGate`），放行全部剩余任务。
 *
 * 生命周期约定：
 * 1. 进程级默认共享 [shared] 与 [sharedMetricsStore] 供 `App` / `AppHilt` 双轨冷启动使用；
 * 2. 演练页等一次性场景必须自行 `new` 实例并传入受控 [CoroutineScope]，退出时调用 [close] 释放超时与 drain 协程；
 * 3. 本类不做硬阻塞，内部只用协程 `delay` 计时与 `CompletableDeferred` 状态订阅。
 */
class StartupOrchestrator(
    scope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    val metricsStore: StartupMetricsStore = StartupMetricsStore(clockMs = clockMs),
) {

    private val orchestratorJob = SupervisorJob(scope.coroutineContext[Job])
    private val orchestratorScope = CoroutineScope(scope.coroutineContext + orchestratorJob)

    private val lock = Any()
    private var started = false
    private var closed = false
    private var timeoutJob: Job? = null
    private val queuedNames = mutableSetOf<String>()
    private val pendingTasks = ArrayDeque<StartupGateTask>()
    private var drainJob: Job? = null

    /** 幂等启动 5s 超时计时协程；若已处于非 WAITING 阶段则不再挂超时。 */
    fun start() {
        synchronized(lock) {
            if (started || closed) return
            started = true
            if (metricsStore.current().stage == StartupGateStage.WAITING) {
                scheduleTimeoutLocked()
            }
        }
    }

    /** 按 [StartupGateTask.name] 去重入队；若编排器已放行或已超时，会立即触发对应级别的调度。 */
    fun enqueue(task: StartupGateTask) {
        synchronized(lock) {
            if (closed || task.name in queuedNames) return
            queuedNames.add(task.name)
            pendingTasks.addLast(task)
            scheduleDrainLocked()
        }
    }

    /** 首屏内容布局完成回调：取消超时计时、幂等升级 [StartupGateStage.CONTENT_LAID_OUT] 并放行全部剩余任务。 */
    fun onContentLaidOut() {
        synchronized(lock) {
            if (closed) return
            timeoutJob?.cancel()
            timeoutJob = null
            metricsStore.markLayoutReady()
            metricsStore.markStage(StartupGateStage.CONTENT_LAID_OUT)
            scheduleDrainLocked()
        }
    }

    /**
     * 关闭首屏门控直接放行（`EXTRA_STARTUP_GATE_ENABLED = false` 对照组使用）。
     *
     * 同样记录 Layout-Ready 里程碑并进入 [StartupGateStage.CONTENT_LAID_OUT]，
     * 但不会把 `gateEnabled` 改回 true。
     */
    fun releaseWithoutGate() {
        synchronized(lock) {
            if (closed) return
            timeoutJob?.cancel()
            timeoutJob = null
            metricsStore.markGateEnabled(false)
            metricsStore.markStage(StartupGateStage.CONTENT_LAID_OUT)
            scheduleDrainLocked()
        }
    }

    /**
     * 挂起等待首次门控裁决结果（[StartupGateStage.CONTENT_LAID_OUT] 或 [StartupGateStage.TIMED_OUT]）。
     *
     * 纯挂起不阻塞线程；若已裁决则立即返回，若编排器先被 [close] 则返回当前快照阶段避免永久悬挂。
     */
    suspend fun awaitContentReadyOrTimeout(): StartupGateStage = coroutineScope {
        val result = CompletableDeferred<StartupGateStage>()
        val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
            val decided = metricsStore.snapshot.first { it.stage != StartupGateStage.WAITING }
            result.complete(decided.stage)
        }
        val closer = launch(start = CoroutineStart.UNDISPATCHED) {
            orchestratorJob.join()
            result.complete(metricsStore.current().stage)
        }
        try {
            result.await()
        } finally {
            watcher.cancel()
            closer.cancel()
        }
    }

    /** 关闭编排器：取消超时计时、drain 循环及正在执行的子任务，后续入队与里程碑回调均忽略。 */
    fun close() {
        val jobsToCancel: List<Job> = synchronized(lock) {
            if (closed) return
            closed = true
            val currentTimeout = timeoutJob
            timeoutJob = null
            val currentDrain = drainJob
            drainJob = null
            pendingTasks.clear()
            listOfNotNull(currentTimeout, currentDrain)
        }
        jobsToCancel.forEach { it.cancel() }
        orchestratorJob.cancel()
    }

    private fun scheduleTimeoutLocked() {
        val job = orchestratorScope.launch(start = CoroutineStart.LAZY) {
            delay(timeoutMs)
            onTimeout()
        }
        timeoutJob = job
        job.start()
    }

    private fun onTimeout() {
        synchronized(lock) {
            if (closed) return
            timeoutJob = null
            if (metricsStore.current().stage == StartupGateStage.WAITING) {
                metricsStore.markStage(StartupGateStage.TIMED_OUT)
                scheduleDrainLocked()
            }
        }
    }

    private fun scheduleDrainLocked() {
        if (closed || drainJob != null) return
        val job = orchestratorScope.launch(start = CoroutineStart.LAZY) { drain() }
        drainJob = job
        job.invokeOnCompletion {
            synchronized(lock) {
                if (drainJob === job) drainJob = null
            }
        }
        job.start()
    }

    private suspend fun drain() {
        while (true) {
            val next = synchronized(lock) {
                if (closed) {
                    drainJob = null
                    return
                }
                val index = pendingTasks.indexOfFirst { isTaskEligibleLocked(it) }
                if (index < 0) {
                    // 在同一把锁内清空 drainJob 再退出，保证此后入队的任务必然看到空引用并重新调度，不丢唤醒。
                    drainJob = null
                    null
                } else {
                    pendingTasks.removeAt(index)
                }
            } ?: break
            try {
                executeTaskSafely(next)
            } catch (e: CancellationException) {
                // 编排器自身被取消时向上抛出终止 drain；单个任务块自行抛取消时跳过它继续 drain 剩余队列。
                if (!orchestratorJob.isActive || closed) throw e
            }
        }
    }

    private fun isTaskEligibleLocked(task: StartupGateTask): Boolean = when (metricsStore.current().stage) {
        StartupGateStage.WAITING -> false
        StartupGateStage.TIMED_OUT -> task.allowTimeout
        StartupGateStage.CONTENT_LAID_OUT -> true
    }

    private suspend fun executeTaskSafely(task: StartupGateTask) {
        val startMs = clockMs()
        var threadName = Thread.currentThread().name
        try {
            withContext(task.dispatcher ?: defaultDispatcher) {
                threadName = Thread.currentThread().name
                task.block()
            }
            metricsStore.recordTask(
                StartupTaskRecord(
                    moduleTag = task.moduleTag,
                    taskName = task.name,
                    phase = StartupTaskPhase.DEFERRED_GATE,
                    threadName = threadName,
                    startOffsetMs = (startMs - metricsStore.processStartTimeMs).coerceAtLeast(0L),
                    durationMs = (clockMs() - startMs).coerceAtLeast(0L),
                    outcome = StartupTaskOutcome.SUCCESS,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            metricsStore.recordTask(
                StartupTaskRecord(
                    moduleTag = task.moduleTag,
                    taskName = task.name,
                    phase = StartupTaskPhase.DEFERRED_GATE,
                    threadName = threadName,
                    startOffsetMs = (startMs - metricsStore.processStartTimeMs).coerceAtLeast(0L),
                    durationMs = (clockMs() - startMs).coerceAtLeast(0L),
                    outcome = StartupTaskOutcome.FAILED,
                    detail = formatFailure(e),
                ),
            )
        }
    }

    private fun formatFailure(e: Throwable): String {
        val message = e.message.orEmpty()
        return if (message.isEmpty()) e.javaClass.simpleName else "${e.javaClass.simpleName}: $message"
    }

    companion object {

        /** 进程级共享启动指标 SSOT：供 `BaseApp`、`App`/`AppHilt`、首屏 Activity 与统计页共同读写。 */
        val sharedMetricsStore: StartupMetricsStore by lazy { StartupMetricsStore() }

        /**
         * 进程级共享门控编排器。
         *
         * 独立于 Application 实例持有 `SupervisorJob`，保证两条轨道任意切换 Application 类后编排器仍可正常工作。
         */
        val shared: StartupOrchestrator by lazy {
            StartupOrchestrator(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                metricsStore = sharedMetricsStore,
            )
        }
    }
}
