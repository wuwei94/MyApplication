package com.example.william.my.benchmarks

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE_ARG = "androidx.benchmark.targetPackageName"

/**
 * 列表滚动帧耗时基准测试
 *
 * 评估比较：
 * 1. 无优化状态 ([CompilationMode.None]) 下的帧耗时分布；
 * 2. 基线配置文件优化状态 ([CompilationMode.Partial]) 下的帧耗时分布。
 *
 * 与 [StartupBenchmark] 的关系：StartupBenchmark 衡量「首次到达第一帧可交互」（timeToInitialDisplayMs），
 * ScrollBenchmark 衡量「页面真正流畅起来」（帧耗时 P50/P90/P95/P99）。两者共用同一套 compilation mode，
 * 在 PR 中同时给出即可定位「冷启动是否变慢」「滑动是否更卡」两类回归。
 *
 * 运行命令（需连接真机并开启 USB 调试）：
 * ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.ScrollBenchmark
 *
 * 生成可读报告（默认递归扫描各模块 build/outputs 下的 benchmarkData.json）：
 * ./tools/benchmark-report.py
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun scrollCompilationNone() = scroll(CompilationMode.None())

    @Test
    fun scrollCompilationBaselineProfiles() = scroll(CompilationMode.Partial())

    private fun scroll(compilationMode: CompilationMode) {
        benchmarkRule.measureRepeated(
            packageName = targetPackageName(),
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compilationMode,
            iterations = 5,
            startupMode = StartupMode.COLD,
        ) {
            pressHome()
            startActivityAndWait()
            flingDirectory(SWIPE_TIMES)
        }
    }

    /** 对首页 DirectoryActivity 内的可滚动列表连续上滑，触发足够多的真实帧 */
    private fun flingDirectory(times: Int) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val width = device.displayWidth
        val height = device.displayHeight
        val downX = width / 2
        val downY = (height * 4) / 5
        val upY = height / 5
        repeat(times) {
            device.swipe(downX, downY, downX, upY, SWIPE_DURATION_MS)
        }
    }

    private companion object {
        const val SWIPE_TIMES = 8
        const val SWIPE_DURATION_MS = 8
    }
}

private fun targetPackageName(): String {
    val pkg = InstrumentationRegistry.getArguments().getString(TARGET_PACKAGE_ARG)
    check(!pkg.isNullOrBlank()) {
        "缺少插桩参数 $TARGET_PACKAGE_ARG。请通过 ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest 运行；" +
            "若手动执行 am instrument，请追加 -e $TARGET_PACKAGE_ARG <被测包名>"
    }
    return pkg
}
