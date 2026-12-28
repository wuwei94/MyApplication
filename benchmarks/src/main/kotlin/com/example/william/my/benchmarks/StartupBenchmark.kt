package com.example.william.my.benchmarks

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val EXTRA_STARTUP_GATE_ENABLED = "startup_gate_enabled"
private const val TARGET_PACKAGE_ARG = "androidx.benchmark.targetPackageName"
private const val DIRECTORY_FIRST_ITEM_TEXT = "UI 交互"
private const val UI_TIMEOUT_MS = 10_000L
private const val ITERATIONS = 5

/**
 * 启动性能基准测试 — 首屏门控开/关 × 预编译档位冷启动对照
 *
 * 评估比较：
 * 1. 首屏门控开启（默认真实冷启动行为）vs 关闭（对照组，立即放行全部延后任务）；
 * 2. 无优化状态 ([CompilationMode.None]) vs 基线配置文件优化状态 ([CompilationMode.Partial])。
 *
 * 目标包名取自插桩参数 androidx.benchmark.targetPackageName（Baseline Profile 插件按被测 APK 自动注入）。
 * startActivityAndWait 仅等待 am start -W 首帧完成，这里继续等待首页目录条目可见并空闲，
 * 确保测量窗口覆盖 reportFullyDrawn()，从而同时产出 timeToInitialDisplayMs 与 timeToFullDisplayMs。
 *
 * 运行命令（需连接真机并开启 USB 调试）：
 * ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.StartupBenchmark
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun startupGateOnCompilationNone() = startup(gateEnabled = true, compilationMode = CompilationMode.None())

    @Test
    fun startupGateOnCompilationPartial() = startup(gateEnabled = true, compilationMode = CompilationMode.Partial())

    @Test
    fun startupGateOffCompilationNone() = startup(gateEnabled = false, compilationMode = CompilationMode.None())

    @Test
    fun startupGateOffCompilationPartial() = startup(gateEnabled = false, compilationMode = CompilationMode.Partial())

    private fun startup(gateEnabled: Boolean, compilationMode: CompilationMode) {
        benchmarkRule.measureRepeated(
            packageName = targetPackageName(),
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilationMode,
            iterations = ITERATIONS,
            startupMode = StartupMode.COLD,
        ) {
            val uiDevice = device
            pressHome()
            startActivityAndWait { intent ->
                intent.putExtra(EXTRA_STARTUP_GATE_ENABLED, gateEnabled)
            }
            checkNotNull(uiDevice.wait(Until.findObject(By.text(DIRECTORY_FIRST_ITEM_TEXT)), UI_TIMEOUT_MS)) {
                "启动后 ${UI_TIMEOUT_MS}ms 内未找到目录页条目「$DIRECTORY_FIRST_ITEM_TEXT」，TTFD 测量窗口未闭合"
            }
            uiDevice.waitForIdle()
        }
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
