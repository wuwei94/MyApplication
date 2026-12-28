package com.example.william.my.core.base.startup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [StartupOrchestrator] 与 [StartupMetricsStore] 单元测试
 *
 * 统一注入 `testScheduler.currentTime` 作为时钟，全部时间推进都走虚拟时钟，无真实 sleep 与线程等待。
 */
class StartupOrchestratorTest {

    @Test
    fun start_beforeTimeoutAndAtTimeout_respectsExactFiveSecondBoundary() = runTest {
        val orchestrator = newOrchestrator()
        val executed = mutableListOf<String>()
        orchestrator.enqueue(
            StartupGateTask(name = "required", moduleTag = "demo", allowTimeout = true) {
                executed.add("required")
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "optional", moduleTag = "demo", allowTimeout = false) {
                executed.add("optional")
            },
        )
        orchestrator.start()

        advanceTimeBy(BEFORE_TIMEOUT_MS)
        runCurrent()
        assertEquals(StartupGateStage.WAITING, orchestrator.metricsStore.current().stage)
        assertTrue(executed.isEmpty())

        advanceTimeBy(ONE_MS)
        runCurrent()
        val snapshot = orchestrator.metricsStore.current()
        assertEquals(StartupGateStage.TIMED_OUT, snapshot.stage)
        assertTrue(snapshot.timedOut)
        assertEquals(listOf("required"), executed)
        assertEquals(1, snapshot.records.size)
        assertEquals(StartupTaskPhase.DEFERRED_GATE, snapshot.records.first().phase)
        orchestrator.close()
    }

    @Test
    fun onContentLaidOut_beforeTimeout_cancelsTimeoutAndReleasesAllTasks() = runTest {
        val orchestrator = newOrchestrator()
        val executed = mutableListOf<String>()
        orchestrator.enqueue(
            StartupGateTask(name = "required", moduleTag = "demo", allowTimeout = true) {
                executed.add("required")
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "optional", moduleTag = "demo", allowTimeout = false) {
                executed.add("optional")
            },
        )
        orchestrator.start()

        advanceTimeBy(BEFORE_TIMEOUT_MS)
        orchestrator.onContentLaidOut()
        advanceUntilIdle()

        val snapshot = orchestrator.metricsStore.current()
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, snapshot.stage)
        assertFalse(snapshot.timedOut)
        assertEquals(BEFORE_TIMEOUT_MS, snapshot.layoutReadyOffsetMs)
        assertEquals(setOf("required", "optional"), executed.toSet())
        assertEquals(2, snapshot.records.size)

        advanceTimeBy(DEFAULT_TIMEOUT_MS * 2)
        runCurrent()
        assertFalse(orchestrator.metricsStore.current().timedOut)
        assertEquals(2, orchestrator.metricsStore.current().records.size)
        orchestrator.close()
    }

    @Test
    fun onContentLaidOut_afterTimeout_releasesDeferredOptionalTasks() = runTest {
        val orchestrator = newOrchestrator()
        val executed = mutableListOf<String>()
        orchestrator.enqueue(
            StartupGateTask(name = "required", moduleTag = "demo", allowTimeout = true) {
                executed.add("required")
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "optional", moduleTag = "demo", allowTimeout = false) {
                executed.add("optional")
            },
        )
        orchestrator.start()

        advanceTimeBy(DEFAULT_TIMEOUT_MS)
        runCurrent()
        assertEquals(listOf("required"), executed)

        advanceTimeBy(AFTER_TIMEOUT_MS)
        runCurrent()
        orchestrator.onContentLaidOut()
        advanceUntilIdle()

        val snapshot = orchestrator.metricsStore.current()
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, snapshot.stage)
        assertTrue(snapshot.timedOut)
        assertEquals(DEFAULT_TIMEOUT_MS + AFTER_TIMEOUT_MS, snapshot.layoutReadyOffsetMs)
        assertEquals(listOf("required", "optional"), executed)
        assertEquals(2, snapshot.records.size)
        orchestrator.close()
    }

    @Test
    fun startAndOnContentLaidOut_repeatedCallsAndSameNameTasks_executeOnlyOnce() = runTest {
        val orchestrator = newOrchestrator()
        var runCount = 0
        orchestrator.start()
        orchestrator.start()
        val task = StartupGateTask(name = "duplicate", moduleTag = "demo", allowTimeout = true) {
            runCount++
        }
        orchestrator.enqueue(task)
        orchestrator.enqueue(task)

        orchestrator.onContentLaidOut()
        orchestrator.onContentLaidOut()
        advanceUntilIdle()

        assertEquals(1, runCount)
        assertEquals(1, orchestrator.metricsStore.current().records.size)
        orchestrator.close()
    }

    @Test
    fun releaseWithoutGate_disablesGateAndReleasesAllQueuedTasks() = runTest {
        val orchestrator = newOrchestrator()
        var optionalRan = false
        orchestrator.start()
        orchestrator.enqueue(
            StartupGateTask(name = "optional", moduleTag = "demo", allowTimeout = false) {
                optionalRan = true
            },
        )

        orchestrator.releaseWithoutGate()
        advanceUntilIdle()

        val snapshot = orchestrator.metricsStore.current()
        assertFalse(snapshot.gateEnabled)
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, snapshot.stage)
        assertTrue(optionalRan)

        advanceTimeBy(DEFAULT_TIMEOUT_MS * 2)
        runCurrent()
        assertFalse(orchestrator.metricsStore.current().timedOut)
        orchestrator.close()
    }

    @Test
    fun awaitContentReadyOrTimeout_whileWaiting_suspendsThenReturnsDecision() = runTest {
        val orchestrator = newOrchestrator()
        var result: StartupGateStage? = null
        val job = launch {
            result = orchestrator.awaitContentReadyOrTimeout()
        }

        runCurrent()
        advanceTimeBy(BEFORE_TIMEOUT_MS)
        runCurrent()
        assertNull(result)
        assertTrue(job.isActive)

        orchestrator.onContentLaidOut()
        runCurrent()
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, result)
        assertFalse(job.isActive)

        val immediate = orchestrator.awaitContentReadyOrTimeout()
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, immediate)
        orchestrator.close()
    }

    @Test
    fun awaitContentReadyOrTimeout_timeoutFirstAndClose_handlesBothDecisions() = runTest {
        val orchestrator = newOrchestrator()
        orchestrator.start()
        var timeoutResult: StartupGateStage? = null
        val timeoutJob = launch {
            timeoutResult = orchestrator.awaitContentReadyOrTimeout()
        }
        runCurrent()
        assertNull(timeoutResult)

        advanceTimeBy(DEFAULT_TIMEOUT_MS)
        runCurrent()
        assertEquals(StartupGateStage.TIMED_OUT, timeoutResult)
        timeoutJob.join()

        val waitingOrchestrator = newOrchestrator()
        var closedResult: StartupGateStage? = null
        val closedWaiter = launch {
            closedResult = waitingOrchestrator.awaitContentReadyOrTimeout()
        }
        runCurrent()
        assertNull(closedResult)
        waitingOrchestrator.close()
        runCurrent()
        assertEquals(StartupGateStage.WAITING, closedResult)
        assertFalse(closedWaiter.isActive)
        orchestrator.close()
    }

    @Test
    fun enqueue_taskExceptions_isolatesFailureAndRethrowsCancellationWithoutFailedRecord() = runTest {
        val orchestrator = newOrchestrator()
        val executed = mutableListOf<String>()
        orchestrator.enqueue(
            StartupGateTask(name = "fail", moduleTag = "demo", allowTimeout = true) {
                throw IllegalStateException("boom")
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "cancel", moduleTag = "demo", allowTimeout = true) {
                throw CancellationException("self cancel")
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "ok", moduleTag = "demo", allowTimeout = true) {
                executed.add("ok")
            },
        )

        orchestrator.onContentLaidOut()
        advanceUntilIdle()

        val afterFirstBatch = orchestrator.metricsStore.current().records
        assertEquals(2, afterFirstBatch.size)
        assertEquals(StartupTaskOutcome.FAILED, afterFirstBatch.first { it.taskName == "fail" }.outcome)
        assertTrue(
            afterFirstBatch.first { it.taskName == "fail" }.detail.contains("IllegalStateException"),
        )
        assertEquals(StartupTaskOutcome.SUCCESS, afterFirstBatch.first { it.taskName == "ok" }.outcome)
        assertEquals(listOf("ok"), executed)

        orchestrator.enqueue(
            StartupGateTask(name = "after", moduleTag = "demo", allowTimeout = true) {
                executed.add("after")
            },
        )
        advanceUntilIdle()
        assertEquals(listOf("ok", "after"), executed)
        orchestrator.close()
    }

    @Test
    fun close_cancelsTimeoutAndRunningTasksAndIgnoresFutureCalls() = runTest {
        val orchestrator = newOrchestrator()
        val executed = mutableListOf<String>()
        orchestrator.enqueue(
            StartupGateTask(name = "hanging", moduleTag = "demo", allowTimeout = true) {
                awaitCancellation()
            },
        )
        orchestrator.enqueue(
            StartupGateTask(name = "next", moduleTag = "demo", allowTimeout = true) {
                executed.add("next")
            },
        )
        orchestrator.start()
        orchestrator.onContentLaidOut()
        runCurrent()

        orchestrator.close()
        orchestrator.close()
        advanceTimeBy(DEFAULT_TIMEOUT_MS * 2)
        runCurrent()

        orchestrator.enqueue(
            StartupGateTask(name = "late", moduleTag = "demo", allowTimeout = true) {
                executed.add("late")
            },
        )
        orchestrator.onContentLaidOut()
        advanceUntilIdle()

        assertTrue(executed.isEmpty())
        assertFalse(orchestrator.metricsStore.current().timedOut)
        assertTrue(orchestrator.metricsStore.current().records.isEmpty())

        val waitingOrchestrator = newOrchestrator()
        waitingOrchestrator.start()
        waitingOrchestrator.close()
        advanceTimeBy(DEFAULT_TIMEOUT_MS * 2)
        runCurrent()
        assertEquals(StartupGateStage.WAITING, waitingOrchestrator.metricsStore.current().stage)
        assertFalse(waitingOrchestrator.metricsStore.current().timedOut)
    }

    @Test
    fun metricsStore_measureSyncAndMilestones_producesAccurateSnapshot() {
        var now = START_MS
        val store = StartupMetricsStore(clockMs = { now })
        store.resetForTrack(trackName = "App", gateEnabled = true, processStartMs = START_MS)

        now = START_MS + 200L
        val returned = store.measureSync(
            moduleTag = "DemoModule",
            taskName = "init()",
            phase = StartupTaskPhase.MODULE_INIT,
        ) {
            now += 50L
            "ok"
        }
        assertEquals("ok", returned)

        val failed = runCatching {
            store.measureSync(
                moduleTag = "CrashModule",
                taskName = "init()",
                phase = StartupTaskPhase.APP_INIT,
            ) {
                now += 30L
                throw IllegalArgumentException("bad param")
            }
        }
        assertTrue(failed.isFailure)

        now = START_MS + 500L
        store.markLayoutReady()
        now = START_MS + 900L
        store.markLayoutReady()
        store.markFullyDrawn()
        now = START_MS + 1_100L
        store.markFullyDrawn()
        store.markGateEnabled(false)
        store.markStage(StartupGateStage.TIMED_OUT)
        store.markStage(StartupGateStage.CONTENT_LAID_OUT)

        val snapshot = store.snapshot.value
        assertEquals("App", snapshot.trackName)
        assertFalse(snapshot.gateEnabled)
        assertEquals(StartupGateStage.CONTENT_LAID_OUT, snapshot.stage)
        assertTrue(snapshot.timedOut)
        assertEquals(1_100L, snapshot.processStartElapsedMs)
        assertEquals(500L, snapshot.layoutReadyOffsetMs)
        assertEquals(900L, snapshot.fullyDrawnOffsetMs)
        assertEquals(2, snapshot.records.size)

        val first = snapshot.records[0]
        assertEquals("DemoModule", first.moduleTag)
        assertEquals(200L, first.startOffsetMs)
        assertEquals(50L, first.durationMs)
        assertEquals(Thread.currentThread().name, first.threadName)
        assertEquals(StartupTaskOutcome.SUCCESS, first.outcome)

        val second = snapshot.records[1]
        assertEquals(StartupTaskOutcome.FAILED, second.outcome)
        assertEquals(30L, second.durationMs)
        assertTrue(second.detail.contains("IllegalArgumentException"))
        assertTrue(second.detail.contains("bad param"))
    }

    private fun TestScope.newOrchestrator(): StartupOrchestrator {
        val dispatcher = StandardTestDispatcher(testScheduler)
        // 不用 backgroundScope：它带 BackgroundWork 标记，advanceUntilIdle 会把其上的协程当闲置后台任务取消。
        val orchestratorOwnerScope = TestScope(dispatcher + Job())
        return StartupOrchestrator(
            scope = orchestratorOwnerScope,
            defaultDispatcher = dispatcher,
            timeoutMs = DEFAULT_TIMEOUT_MS,
            clockMs = { testScheduler.currentTime },
            metricsStore = StartupMetricsStore(clockMs = { testScheduler.currentTime }),
        )
    }

    companion object {

        private const val ONE_MS = 1L
        private const val BEFORE_TIMEOUT_MS = 4_999L
        private const val AFTER_TIMEOUT_MS = 1_000L
        private const val START_MS = 10_000L
    }
}
