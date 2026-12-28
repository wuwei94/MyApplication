package com.example.william.my.core.base.startup

import kotlinx.coroutines.CompletableDeferred

/**
 * 异步服务就绪门闩
 *
 * 基于 [CompletableDeferred] 实现单次放行信号：多个协程挂起在 [await] 上时不占用线程，
 * [complete] 或 [completeExceptionally] 会把结果同时分发给全部等待者。
 * 一个实例只对应一次就绪周期；需要重开一轮门控时请新建实例，避免历史完成状态泄漏到下一轮。
 */
class StartupServiceLatch {

    private val deferred = CompletableDeferred<Unit>()

    /** 纯挂起等待门闩完成：正常完成时返回，异常完成时向当前协程抛出对应异常。 */
    suspend fun await() {
        deferred.await()
    }

    /** 标记服务已就绪并唤醒所有等待者；已完成后重复调用返回 false。 */
    fun complete(): Boolean = deferred.complete(Unit)

    /** 以服务异常结束等待并通知所有等待者；已完成后重复调用返回 false。 */
    fun completeExceptionally(cause: Throwable): Boolean = deferred.completeExceptionally(cause)

    /** 门闩是否已经完成（含异常完成）。 */
    val isCompleted: Boolean
        get() = deferred.isCompleted
}
