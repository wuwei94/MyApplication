package com.example.william.my.core.base.startup

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [StartupServiceLatch] 单元测试
 *
 * 覆盖多协程唤醒、幂等完成、异常广播与单等待者取消隔离。
 */
class StartupServiceLatchTest {

    @Test
    fun await_multipleSuspendedWaiters_allResumeAfterSingleComplete() = runTest {
        val latch = StartupServiceLatch()
        val resumed = mutableSetOf<Int>()
        val jobs = (1..WAITER_COUNT).map { index ->
            backgroundScope.launch {
                latch.await()
                resumed.add(index)
            }
        }

        runCurrent()
        assertTrue(resumed.isEmpty())
        assertFalse(latch.isCompleted)

        assertTrue(latch.complete())
        assertTrue(latch.isCompleted)
        assertFalse(latch.complete())
        runCurrent()

        assertEquals((1..WAITER_COUNT).toSet(), resumed)
        assertTrue(jobs.all { it.isCompleted })
    }

    @Test
    fun complete_beforeAwait_subsequentAwaitReturnsImmediately() = runTest {
        val latch = StartupServiceLatch()
        assertTrue(latch.complete())

        latch.await()

        assertTrue(latch.isCompleted)
    }

    @Test
    fun completeExceptionally_propagatesSameFailureToAllWaitersAndFutureCallers() = runTest {
        val latch = StartupServiceLatch()
        val failures = mutableListOf<String>()
        val started = CompletableDeferred<Unit>()
        var readyCount = 0
        repeat(WAITER_COUNT) {
            backgroundScope.launch {
                readyCount++
                if (readyCount == WAITER_COUNT) started.complete(Unit)
                try {
                    latch.await()
                } catch (e: IllegalStateException) {
                    failures.add(e.message.orEmpty())
                }
            }
        }

        started.await()
        runCurrent()
        assertTrue(failures.isEmpty())
        assertFalse(latch.isCompleted)

        assertTrue(latch.completeExceptionally(IllegalStateException("service init failed")))
        assertFalse(latch.complete())
        runCurrent()

        assertTrue(latch.isCompleted)
        assertEquals(List(WAITER_COUNT) { "service init failed" }, failures)

        val lateResult = runCatching { latch.await() }
        assertTrue(lateResult.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun await_singleWaiterCancelled_doesNotCancelLatchOrOtherWaiters() = runTest {
        val latch = StartupServiceLatch()
        var cancelledWaiterFinished = false
        val survivorResumed = CompletableDeferred<Boolean>()

        val shortLived = backgroundScope.launch {
            try {
                latch.await()
            } finally {
                cancelledWaiterFinished = true
            }
        }
        val survivor = backgroundScope.launch {
            latch.await()
            survivorResumed.complete(true)
        }

        runCurrent()
        shortLived.cancel()
        runCurrent()
        assertTrue(cancelledWaiterFinished)
        assertFalse(survivor.isCompleted)
        assertFalse(latch.isCompleted)

        assertTrue(latch.complete())
        runCurrent()

        assertTrue(survivorResumed.await())
        assertTrue(survivor.isCompleted)
    }

    companion object {

        private const val WAITER_COUNT = 4
    }
}
