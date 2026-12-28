package com.example.william.my.module.performance.activity

import android.os.Bundle
import com.example.william.my.basic.basic_shared.activity.BasicResponseActivity
import com.example.william.my.core.base.coroutine.collectWithLifecycle
import com.example.william.my.core.base.startup.StartupMetricsSnapshot
import com.example.william.my.core.base.startup.StartupOrchestrator
import com.example.william.my.core.base.startup.StartupTaskPhase
import com.example.william.my.core.base.startup.StartupTaskRecord
import java.util.Locale

/**
 * 启动耗时与门控统计 — 双轨冷启动模块耗时与 TTID/TTFD 里程碑看板
 *
 * 核心机制与避坑点：
 * 1. 单一事实源订阅：进程级 StartupMetricsStore 以 StateFlow 发布不可变快照，页面通过 collectWithLifecycle 绑定 Lifecycle 自动启停收集，不会在后台持续刷新 UI
 * 2. 双轨对等口径：手动轨 App 与 Hilt 轨 AppHilt 复用同一 sharedMetricsStore；切换轨道后 resetForTrack 会重置当前轨道名并清空上一轮记录，timedOut 采用粘性标记记录本次冷启动是否触发过超时
 * 3. TTID 与 TTFD 区别：Layout-Ready 偏移来自首屏列表首次布局后的 doOnNextLayout + post + STARTED 里程碑，reportFullyDrawn 紧邻其后调用并记录偏移，精确测量以 Macrobenchmark 的 timeToInitialDisplayMs / timeToFullDisplayMs 为准
 *
 * 官方参考：
 * https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
 */
class StartupMetricsActivity : BasicResponseActivity() {

    override fun initView(savedInstanceState: Bundle?) {
        super.initView(savedInstanceState)
        showDescription(
            """
            正在订阅进程级 StartupMetricsStore...

            本页展示真实冷启动双轨（App / AppHilt）的模块细分耗时、Layout-Ready 与 reportFullyDrawn 偏移以及延后门控任务执行记录。
            """.trimIndent(),
        )
        StartupOrchestrator.sharedMetricsStore.snapshot.collectWithLifecycle(this) { snapshot ->
            renderSnapshot(snapshot)
        }
    }

    override fun buildList(): ArrayList<String> = arrayListOf(
        "1. 查看双轨切换说明与当前生效轨道",
        "2. 查看 Macrobenchmark 门控开/关对照命令",
        "3. 查看 Baseline Profile 生成与精准编译命令",
    )

    override fun onRecyclerClick(position: Int, string: String) {
        super.onRecyclerClick(position, string)
        when (position) {
            0 -> appendTrackGuide()
            1 -> appendMacrobenchmarkGuide()
            2 -> appendBaselineProfileGuide()
        }
    }

    private fun renderSnapshot(snapshot: StartupMetricsSnapshot) {
        updateLog(
            KEY_TRACK,
            "当前轨道=${snapshot.trackName.ifEmpty { "未初始化" }} | 门控开关=${if (snapshot.gateEnabled) "开启" else "关闭"} | 当前阶段=${snapshot.stage} | 曾触发超时=${snapshot.timedOut}",
        )
        updateLog(
            KEY_MILESTONE,
            buildString {
                append("进程已流逝=${snapshot.processStartElapsedMs}ms")
                append(" | Layout-Ready 偏移=${formatOffset(snapshot.layoutReadyOffsetMs)}")
                append(" | FullyDrawn 偏移=${formatOffset(snapshot.fullyDrawnOffsetMs)}")
            },
        )
        updateLog(KEY_COUNT, "已采集任务记录 ${snapshot.records.size} 条（按阶段分组、组内按起始偏移排序）")

        val grouped = snapshot.records.groupBy { it.phase }
        for (phase in StartupTaskPhase.entries) {
            val key = phaseKey(phase)
            val items = grouped[phase].orEmpty().sortedBy { it.startOffsetMs }
            if (items.isEmpty()) {
                removeUpdatingLog(key)
                continue
            }
            updateLog(key, buildPhaseBlock(phase, items))
        }
    }

    private fun buildPhaseBlock(phase: StartupTaskPhase, items: List<StartupTaskRecord>): String = buildString {
        appendLine("── [${phase.name}] 共 ${items.size} 项 ──")
        items.forEach { record ->
            append("  [${record.moduleTag}] ${record.taskName} | 线程=${record.threadName} | 起始+${record.startOffsetMs}ms | 耗时${record.durationMs}ms | ${record.outcome}")
            if (record.detail.isNotEmpty()) {
                append(" | ${record.detail}")
            }
            appendLine()
        }
    }.trimEnd()

    private fun formatOffset(offsetMs: Long?): String = offsetMs?.let { String.format(Locale.US, "%dms", it) } ?: "未到达"

    private fun phaseKey(phase: StartupTaskPhase): String = "phase_${phase.name}"

    private fun appendTrackGuide() {
        val current = StartupOrchestrator.sharedMetricsStore.current()
        appendLog("→ 当前生效轨道：${current.trackName}，门控=${if (current.gateEnabled) "开启" else "关闭"}，阶段=${current.stage}")
        appendLog("✓ 双轨切换方法：修改 app/src/main/AndroidManifest.xml 中 application 的 android:name（.app.App 或 .app.AppHilt）后冷启动进程即可横评，两轨采集代码与延后门控任务完全一致")
    }

    private fun appendMacrobenchmarkGuide() {
        appendLog("→ Macrobenchmark 门控开关对照（需连接真机或已启动模拟器）")
        appendLog("  ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.StartupBenchmark")
        appendLog("✓ StartupBenchmark 内含门控开启 / 关闭 × CompilationMode.None / Partial 四组用例，报告输出 timeToInitialDisplayMs 与 timeToFullDisplayMs")
    }

    private fun appendBaselineProfileGuide() {
        appendLog("→ Baseline Profile 采集（AGP 自动把设备端产物拉回 benchmarks/build/outputs/）")
        appendLog("  ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator")
        appendLog("→ 一键收集到固定目录（输出在 benchmarks/build/intermediates/baselineprofiles/）")
        appendLog("  ./gradlew :benchmarks:collectNonMinifiedReleaseBaselineProfile -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator")
        appendLog("✓ 将主基线规则放入 app/src/main/generated/baselineProfiles/baseline-prof.txt 后重新打包 Release 即可随包生效")
    }

    companion object {

        private const val KEY_TRACK = "summary_track"
        private const val KEY_MILESTONE = "summary_milestone"
        private const val KEY_COUNT = "summary_count"
    }
}
