package com.example.william.my.core.base.startup

import kotlinx.coroutines.CoroutineDispatcher

/** 外部透传首屏门控开关的 Intent Extra，默认开启（`true`）。 */
const val EXTRA_STARTUP_GATE_ENABLED = "startup_gate_enabled"

/** 首屏 Layout-Ready 门控默认超时时间：5 秒，超时后先放行必要延后任务。 */
const val DEFAULT_TIMEOUT_MS = 5_000L

/**
 * 首屏门控所处阶段
 *
 * [TIMED_OUT] 只代表超时率先到达；后续首屏布局完成升级到 [CONTENT_LAID_OUT] 后，
 * 快照中的 `timedOut` 仍保留 true，用于回看冷启动是否发生过超时竞速。
 */
enum class StartupGateStage {
    WAITING,
    TIMED_OUT,
    CONTENT_LAID_OUT,
}

/** 启动任务执行结果。 */
enum class StartupTaskOutcome {
    SUCCESS,
    FAILED,
}

/** 启动耗时埋点所属阶段，用于在统计页按阶段还原真实执行链路。 */
enum class StartupTaskPhase {
    APP_INIT,
    ROUTE_REGISTER,
    MODULE_INIT,
    MODULE_ASYNC,
    DEFERRED_GATE,
}

/**
 * 单次启动任务耗时记录
 *
 * @param startOffsetMs 距当前轨道进程启动基准的偏移毫秒
 * @param durationMs 任务自身耗时毫秒
 * @param detail 失败时的异常类名与摘要，成功时为空串
 */
data class StartupTaskRecord(
    val moduleTag: String,
    val taskName: String,
    val phase: StartupTaskPhase,
    val threadName: String,
    val startOffsetMs: Long,
    val durationMs: Long,
    val outcome: StartupTaskOutcome,
    val detail: String = "",
)

/**
 * 启动指标不可变快照
 *
 * @param processStartElapsedMs 快照生成时刻距进程启动基准已流逝的毫秒
 * @param layoutReadyOffsetMs 首次内容布局完成距进程启动基准的偏移毫秒（TTID 参考）
 * @param fullyDrawnOffsetMs 首次完全绘制距进程启动基准的偏移毫秒（TTFD 参考）
 */
data class StartupMetricsSnapshot(
    val trackName: String,
    val gateEnabled: Boolean,
    val stage: StartupGateStage,
    val timedOut: Boolean,
    val processStartElapsedMs: Long,
    val layoutReadyOffsetMs: Long?,
    val fullyDrawnOffsetMs: Long?,
    val records: List<StartupTaskRecord>,
)

/**
 * 受首屏门控约束的延后任务
 *
 * @param allowTimeout true 表示超时后即可放行；false 表示必须等首屏 CONTENT_LAID_OUT 后才放行
 * @param dispatcher 可选执行调度器；为 null 时回退到编排器的 `defaultDispatcher`，绝不默认占用主线程
 */
class StartupGateTask(
    val name: String,
    val moduleTag: String,
    val allowTimeout: Boolean,
    val dispatcher: CoroutineDispatcher? = null,
    val block: suspend () -> Unit,
)
