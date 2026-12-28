package com.example.william.my.core.base.startup

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 启动耗时与里程碑进程内单一事实源（SSOT）
 *
 * 所有读写都在同一把锁内串行完成，外部通过 [snapshot] 订阅不可变快照。
 * 时钟通过 [clockMs] 注入：线上取 `SystemClock.elapsedRealtime()`，单测替换为虚拟时钟即可精确断言毫秒偏移。
 */
class StartupMetricsStore(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
) {

    private val lock = Any()

    private var processStartMs: Long = clockMs()
    private var trackName: String = ""
    private var gateEnabled: Boolean = true
    private var stage: StartupGateStage = StartupGateStage.WAITING
    private var timedOut: Boolean = false
    private var layoutReadyMs: Long? = null
    private var fullyDrawnMs: Long? = null
    private val records: MutableList<StartupTaskRecord> = mutableListOf()

    private val _snapshot = MutableStateFlow(buildSnapshotLocked())
    val snapshot: StateFlow<StartupMetricsSnapshot> = _snapshot.asStateFlow()

    /** 当前轨道进程启动基准时刻（`elapsedRealtime` 毫秒），供计算任务 `startOffsetMs`。 */
    val processStartTimeMs: Long
        get() = synchronized(lock) { processStartMs }

    /** 读取即时快照（包含按当前时钟计算的 `processStartElapsedMs`，但不触发重复发射）。 */
    fun current(): StartupMetricsSnapshot = synchronized(lock) { buildSnapshotLocked() }

    /**
     * 切换或初始化一条启动轨道的统计现场。
     *
     * 必须在轨道自身的子模块 `init()` 之前调用，避免清空刚采集到的模块初始化耗时。
     */
    fun resetForTrack(
        trackName: String,
        gateEnabled: Boolean = true,
        processStartMs: Long = clockMs(),
    ) {
        synchronized(lock) {
            this.processStartMs = processStartMs
            this.trackName = trackName
            this.gateEnabled = gateEnabled
            this.stage = StartupGateStage.WAITING
            this.timedOut = false
            this.layoutReadyMs = null
            this.fullyDrawnMs = null
            this.records.clear()
            emitLocked()
        }
    }

    fun markGateEnabled(enabled: Boolean) {
        synchronized(lock) {
            if (gateEnabled == enabled) return
            gateEnabled = enabled
            emitLocked()
        }
    }

    fun markStage(nextStage: StartupGateStage) {
        synchronized(lock) {
            val changed = stage != nextStage || (nextStage == StartupGateStage.TIMED_OUT && !timedOut)
            if (!changed) return
            stage = nextStage
            if (nextStage == StartupGateStage.TIMED_OUT) timedOut = true
            emitLocked()
        }
    }

    /** 首次内容布局完成里程碑：幂等记录，重复回调不覆盖首次冷启动偏移。 */
    fun markLayoutReady() {
        synchronized(lock) {
            if (layoutReadyMs != null) return
            layoutReadyMs = clockMs()
            emitLocked()
        }
    }

    /** 首次完全绘制里程碑：幂等记录，需紧邻 `Activity.reportFullyDrawn()` 调用。 */
    fun markFullyDrawn() {
        synchronized(lock) {
            if (fullyDrawnMs != null) return
            fullyDrawnMs = clockMs()
            emitLocked()
        }
    }

    fun recordTask(record: StartupTaskRecord) {
        synchronized(lock) {
            records.add(record)
            emitLocked()
        }
    }

    /**
     * 同步执行一段启动逻辑并记录耗时与结果。
     *
     * 保持原有同步调用语义：无论成功还是抛异常都只记录一次，原异常原样抛出，绝不吞异常。
     */
    fun <T> measureSync(
        moduleTag: String,
        taskName: String,
        phase: StartupTaskPhase,
        block: () -> T,
    ): T {
        val startMs = clockMs()
        val threadName = Thread.currentThread().name
        try {
            val result = block()
            val endMs = clockMs()
            recordTask(
                StartupTaskRecord(
                    moduleTag = moduleTag,
                    taskName = taskName,
                    phase = phase,
                    threadName = threadName,
                    startOffsetMs = (startMs - processStartTimeMs).coerceAtLeast(0L),
                    durationMs = (endMs - startMs).coerceAtLeast(0L),
                    outcome = StartupTaskOutcome.SUCCESS,
                ),
            )
            return result
        } catch (e: Throwable) {
            val endMs = clockMs()
            recordTask(
                StartupTaskRecord(
                    moduleTag = moduleTag,
                    taskName = taskName,
                    phase = phase,
                    threadName = threadName,
                    startOffsetMs = (startMs - processStartTimeMs).coerceAtLeast(0L),
                    durationMs = (endMs - startMs).coerceAtLeast(0L),
                    outcome = StartupTaskOutcome.FAILED,
                    detail = formatFailure(e),
                ),
            )
            throw e
        }
    }

    private fun buildSnapshotLocked(): StartupMetricsSnapshot {
        val now = clockMs()
        return StartupMetricsSnapshot(
            trackName = trackName,
            gateEnabled = gateEnabled,
            stage = stage,
            timedOut = timedOut,
            processStartElapsedMs = (now - processStartMs).coerceAtLeast(0L),
            layoutReadyOffsetMs = layoutReadyMs?.let { (it - processStartMs).coerceAtLeast(0L) },
            fullyDrawnOffsetMs = fullyDrawnMs?.let { (it - processStartMs).coerceAtLeast(0L) },
            records = records.toList(),
        )
    }

    private fun emitLocked() {
        _snapshot.value = buildSnapshotLocked()
    }

    private fun formatFailure(e: Throwable): String {
        val message = e.message.orEmpty()
        return if (message.isEmpty()) e.javaClass.simpleName else "${e.javaClass.simpleName}: $message"
    }
}
