package com.example.william.my.benchmarks

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE_ARG = "androidx.benchmark.targetPackageName"
private const val DIRECTORY_FIRST_ITEM_TEXT = "UI 交互"
private const val DIRECTORY_SECOND_ITEM_TEXT = "多媒体"
private const val CATEGORY_FIRST_ENTRY_TEXT = "官方控件"
private const val UI_TIMEOUT_MS = 10_000L
private const val SWIPE_STEPS = 30

/**
 * Baseline Profile 生成器 — 覆盖冷启动首页与二级页浏览主路径（CUJ）
 *
 * 用于为 App 生成基线配置文件 (baseline-prof.txt)，提前将热点代码编译为机器码，提升冷启动与首屏渲染性能。
 * 采集旅程：冷启动首页 → 等目录列表出现 → 点击「UI 交互」进入二级页并等列表出现 → 轻微上下滑动 → 返回首页。
 * 目标包名取自插桩参数 androidx.benchmark.targetPackageName（Baseline Profile 插件按被测 APK 自动注入）。
 *
 * 运行命令（需连接真机并开启 USB 调试）：
 * ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generateBaselineProfile() {
        baselineProfileRule.collect(
            packageName = targetPackageName(),
            includeInStartupProfile = true,
        ) {
            val uiDevice = device
            pressHome()
            startActivityAndWait()
            val firstItem = checkNotNull(uiDevice.wait(Until.findObject(By.text(DIRECTORY_FIRST_ITEM_TEXT)), UI_TIMEOUT_MS)) {
                "启动后 ${UI_TIMEOUT_MS}ms 内未等到目录页条目「$DIRECTORY_FIRST_ITEM_TEXT」"
            }

            firstItem.click()
            checkNotNull(uiDevice.wait(Until.findObject(By.text(CATEGORY_FIRST_ENTRY_TEXT)), UI_TIMEOUT_MS)) {
                "点击「$DIRECTORY_FIRST_ITEM_TEXT」后 ${UI_TIMEOUT_MS}ms 内未等到二级页条目「$CATEGORY_FIRST_ENTRY_TEXT」"
            }

            swipeSlightly(uiDevice)

            uiDevice.pressBack()
            checkNotNull(uiDevice.wait(Until.findObject(By.text(DIRECTORY_SECOND_ITEM_TEXT)), UI_TIMEOUT_MS)) {
                "返回首页后 ${UI_TIMEOUT_MS}ms 内未重新等到目录页条目「$DIRECTORY_SECOND_ITEM_TEXT」"
            }
            uiDevice.waitForIdle()
        }
    }

    private fun swipeSlightly(device: UiDevice) {
        val startX = device.displayWidth / 2
        val startY = (device.displayHeight * 3) / 5
        val endY = (device.displayHeight * 2) / 5
        device.swipe(startX, startY, startX, endY, SWIPE_STEPS)
        device.swipe(startX, endY, startX, startY, SWIPE_STEPS)
        device.waitForIdle()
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
