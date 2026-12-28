package com.example.william.my.module.performance.activity

import android.os.Bundle
import android.os.SystemClock
import com.example.william.my.basic.basic_shared.activity.BasicResponseActivity
import com.example.william.my.core.base.startup.DEFAULT_TIMEOUT_MS
import com.example.william.my.core.base.startup.StartupGateTask
import com.example.william.my.core.base.startup.StartupMetricsStore
import com.example.william.my.core.base.startup.StartupOrchestrator
import com.example.william.my.core.base.startup.StartupServiceLatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 启动门控演练 — Layout-Ready 与 5s 超时竞速及 CompletableDeferred 服务门闩
 *
 * 核心机制与避坑点：
 * 1. 竞速裁决规则：WAITING 阶段任务只排队不执行；5s 超时先到仅放行 allowTimeout=true 的任务，首屏 Layout-Ready 先到则取消超时并放行全部任务；超时后首屏迟到会再升级到 CONTENT_LAID_OUT 放行可选预热
 * 2. 门闩单次语义：CompletableDeferred 一旦完成便不可重置，completeExceptionally 会把同一异常抛给所有挂起在 await 的协程；重复 complete 返回 false
 * 3. 会话隔离与取消：本页每次演练都 new 独立 Orchestrator 与 Latch，不触碰进程级 sharedMetricsStore；切项或退出页面必须取消会话 Scope 并 close 编排器，防止超时协程泄漏
 *
 * 官方参考：
 * https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/-completable-deferred.html
 */
class StartupGateActivity : BasicResponseActivity() {

    private data class DemoSession(
        val scope: CoroutineScope,
        val latch: StartupServiceLatch,
        val orchestrator: StartupOrchestrator,
    )

    private var currentSession: DemoSession? = null

    override fun initView(savedInstanceState: Bundle?) {
        super.initView(savedInstanceState)
        showDescription(
            """
            启动门控 + 服务门闩独立演练场（每次点击自动重置独立实例，不污染冷启动统计）

            • 冷启动真实统计请前往「启动耗时与门控统计」页查看；
            • 本页所有计时均使用协程 delay 模拟首屏或任务耗时，不占用主线程；
            • 第 2 项会真实等待约 5 秒超时窗口，可切到其它项立即中止当前演练。
            """.trimIndent(),
        )
    }

    override fun buildList(): ArrayList<String> = arrayListOf(
        "1. 演示 5 秒内 Layout-Ready 先到取消超时",
        "2. 演示 5 秒超时先到，必要任务放行但重型预热仍等首屏",
        "3. 演示服务门闩完成后多协程同时唤醒",
        "4. 演示服务门闩异常传播给全部等待者",
        "5. 演示挂起等待服务门闩不阻塞主线程",
        "6. 取消当前演练会话",
    )

    override fun onRecyclerClick(position: Int, string: String) {
        super.onRecyclerClick(position, string)
        when (position) {
            0 -> demoLayoutReadyFirst()
            1 -> demoTimeoutFirst()
            2 -> demoLatchMultiWaiter()
            3 -> demoLatchException()
            4 -> demoLatchNonBlocking()
            5 -> cancelActiveSession()
        }
    }

    override fun onDestroy() {
        cancelCurrentSession()
        super.onDestroy()
    }

    private fun demoLayoutReadyFirst() {
        val session = newSession("5s 内 Layout-Ready 先到")
        session.orchestrator.enqueue(
            StartupGateTask(
                name = "DemoRequiredTask",
                moduleTag = "Demo",
                allowTimeout = true,
            ) {
                delay(SIMULATED_TASK_COST_MS)
                appendLog("✓ 必要延后任务执行完成")
            },
        )
        session.orchestrator.enqueue(
            StartupGateTask(
                name = "DemoOptionalTask",
                moduleTag = "Demo",
                allowTimeout = false,
            ) {
                delay(SIMULATED_TASK_COST_MS)
                appendLog("✓ 可选预热任务执行完成（本应在超时前被首屏释放）")
            },
        )
        appendLog("→ 已入队 2 个任务并启动 5s 超时计时，模拟首屏将在 ${EARLY_LAYOUT_READY_DELAY_MS}ms 后完成布局")

        session.scope.launch {
            val stage = session.orchestrator.awaitContentReadyOrTimeout()
            appendLog("✓ awaitContentReadyOrTimeout 挂起恢复，裁决结果 stage=$stage")
        }
        session.scope.launch {
            delay(EARLY_LAYOUT_READY_DELAY_MS)
            session.orchestrator.onContentLaidOut()
            appendLog("✓ 模拟首屏 Layout-Ready 到达，超时协程已取消，阶段升级为 CONTENT_LAID_OUT")
        }
    }

    private fun demoTimeoutFirst() {
        val session = newSession("5s 超时先到（约 5 秒后观察必要任务放行）")
        session.orchestrator.enqueue(
            StartupGateTask(
                name = "DemoRequiredTask",
                moduleTag = "Demo",
                allowTimeout = true,
            ) {
                appendLog("✓ 必要延后任务立即执行（allowTimeout=true，超时后即可运行）")
            },
        )
        session.orchestrator.enqueue(
            StartupGateTask(
                name = "DemoOptionalWarmupTask",
                moduleTag = "Demo",
                allowTimeout = false,
            ) {
                appendLog("✓ 可选重型预热任务终于执行（allowTimeout=false，一直等到迟到首屏完成）")
            },
        )
        appendLog("→ 已入队必要任务与可选预热任务，模拟首屏将在 ${DEFAULT_TIMEOUT_MS + LATE_LAYOUT_READY_EXTRA_MS}ms 后才布局完成")

        session.scope.launch {
            val stage = session.orchestrator.awaitContentReadyOrTimeout()
            appendLog("✓ 门控首次裁决已产生：stage=$stage，注意可选预热任务仍未执行")
        }
        session.scope.launch {
            delay(DEFAULT_TIMEOUT_MS + LATE_LAYOUT_READY_EXTRA_MS)
            session.orchestrator.onContentLaidOut()
            appendLog("→ 模拟迟到首屏布局完成，升级 CONTENT_LAID_OUT 放行可选预热")
        }
    }

    private fun demoLatchMultiWaiter() {
        val session = newSession("服务门闩多协程同时唤醒")
        repeat(LATCH_WAITER_COUNT) { index ->
            val waiterId = index + 1
            session.scope.launch {
                val startMs = SystemClock.elapsedRealtime()
                appendLog("→ 协程 $waiterId 开始挂起 latch.await()")
                session.latch.await()
                val waitedMs = SystemClock.elapsedRealtime() - startMs
                appendLog("✓ 协程 $waiterId 被唤醒，共挂起等待 ${waitedMs}ms")
            }
        }
        session.scope.launch {
            delay(LATCH_RELEASE_DELAY_MS)
            val completed = session.latch.complete()
            appendLog("✓ 主线程调用 latch.complete() 返回 $completed，isCompleted=${session.latch.isCompleted}")
        }
    }

    private fun demoLatchException() {
        val session = newSession("服务门闩异常传播")
        repeat(LATCH_WAITER_COUNT) { index ->
            val waiterId = index + 1
            session.scope.launch {
                try {
                    session.latch.await()
                    appendLog("✗ 协程 $waiterId 意外正常返回（异常演示下不应出现）")
                } catch (e: IllegalStateException) {
                    appendLog("✗ 协程 $waiterId 捕获门闩异常：${e.javaClass.simpleName}: ${e.message}")
                }
            }
        }
        session.scope.launch {
            delay(LATCH_RELEASE_DELAY_MS)
            val firstResult = session.latch.completeExceptionally(IllegalStateException(LATCH_EXCEPTION_MESSAGE))
            val secondResult = session.latch.complete()
            appendLog("→ completeExceptionally 返回 $firstResult，随后再次 complete 返回 $secondResult（门闩已终结不可复用）")
        }
    }

    private fun demoLatchNonBlocking() {
        val session = newSession("挂起等待不阻塞主线程")
        val clickTimeMs = SystemClock.elapsedRealtime()
        session.scope.launch {
            session.latch.await()
            val totalMs = SystemClock.elapsedRealtime() - clickTimeMs
            appendLog("✓ 等待协程在发起后 ${totalMs}ms 被唤醒并继续执行")
        }
        appendLog("✓ 主线程发起 latch.await() 后立即执行到下一行日志，耗时 ${SystemClock.elapsedRealtime() - clickTimeMs}ms（未被挂起阻塞）")

        session.scope.launch {
            delay(LATCH_NON_BLOCKING_DELAY_MS)
            session.latch.complete()
            appendLog("→ ${LATCH_NON_BLOCKING_DELAY_MS}ms 后由主线程主动放行 latch.complete()")
        }
    }

    private fun cancelActiveSession() {
        cancelCurrentSession()
        appendLog("✓ 已取消当前演练会话：超时计时、drain 循环及全部等待协程已释放")
    }

    private fun newSession(title: String): DemoSession {
        cancelCurrentSession()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val latch = StartupServiceLatch()
        val orchestrator = StartupOrchestrator(
            scope = scope,
            defaultDispatcher = Dispatchers.Default,
            timeoutMs = DEFAULT_TIMEOUT_MS,
            metricsStore = StartupMetricsStore(),
        )
        orchestrator.start()
        val session = DemoSession(scope = scope, latch = latch, orchestrator = orchestrator)
        currentSession = session
        appendLog("→ 开始演练：$title（独立实例，进程级统计不受影响）")
        return session
    }

    private fun cancelCurrentSession() {
        currentSession?.let { session ->
            session.scope.cancel()
            session.orchestrator.close()
            session.latch.completeExceptionally(CancellationException("演练会话已取消"))
        }
        currentSession = null
    }

    companion object {

        private const val SIMULATED_TASK_COST_MS = 100L
        private const val EARLY_LAYOUT_READY_DELAY_MS = 800L
        private const val LATE_LAYOUT_READY_EXTRA_MS = 500L
        private const val LATCH_RELEASE_DELAY_MS = 300L
        private const val LATCH_NON_BLOCKING_DELAY_MS = 800L
        private const val LATCH_WAITER_COUNT = 3
        private const val LATCH_EXCEPTION_MESSAGE = "演示服务初始化失败"
    }
}
