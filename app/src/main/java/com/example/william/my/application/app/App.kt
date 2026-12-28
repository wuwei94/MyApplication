package com.example.william.my.application.app

import android.os.Process
import com.blankj.utilcode.util.CrashUtils
import com.example.william.my.application.di.AppPageRoutesProvider
import com.example.william.my.basic.basic_lib.MyLibEventBusIndex
import com.example.william.my.basic.basic_shared.navigator.AppPageRegistry
import com.example.william.my.basic.basic_shared.utils.Utils
import com.example.william.my.core.base.app.BaseApp
import com.example.william.my.core.base.eventbus.EventBusHelper
import com.example.william.my.core.base.startup.StartupGateTask
import com.example.william.my.core.base.startup.StartupOrchestrator
import com.example.william.my.core.base.startup.StartupTaskPhase
import com.example.william.my.module.arch.app.ArchApp
import com.example.william.my.module.event.app.EventApp
import com.example.william.my.module.flutter.app.FlutterApp
import com.example.william.my.module.widget_thirdparty.app.WidgetThirdpartyApp
import com.example.william.my.modules.module_event.MyEventEventBusIndex

/**
 * 应用入口 Application。
 *
 * 负责注册各模块的 AppInit 初始化逻辑，并在启动时初始化崩溃捕获与 EventBus。
 *
 * 提示：gradlew :app:dependencies 可查询 app 依赖。
 */
class App : BaseApp() {

    override fun onCreate() {
        super.onCreate()

        val store = StartupOrchestrator.sharedMetricsStore
        // 手动版 Application 不经 Hilt 组件注入，直接复用各 PageModule 声明的路由注册到全局注册表
        store.measureSync(
            moduleTag = TRACK_APP,
            taskName = "AppPageRegistry.registerAll",
            phase = StartupTaskPhase.ROUTE_REGISTER,
        ) {
            AppPageRegistry.registerAll(AppPageRoutesProvider.collectRoutes())
        }

        store.measureSync(moduleTag = TRACK_APP, taskName = "initCrash", phase = StartupTaskPhase.APP_INIT) {
            initCrash()
        }

        store.measureSync(moduleTag = TRACK_APP, taskName = "initEventBus", phase = StartupTaskPhase.APP_INIT) {
            initEventBus()
        }
    }

    override fun initApp() {
        val orchestrator = StartupOrchestrator.shared
        orchestrator.metricsStore.resetForTrack(
            trackName = TRACK_APP,
            gateEnabled = true,
            processStartMs = Process.getStartElapsedRealtime(),
        )
        orchestrator.start()
        registerCommonDeferredGateTasks(orchestrator)

        registerAppInit(EventApp::class.java)
        registerAppInit(ArchApp::class.java)

        registerAppInit(WidgetThirdpartyApp::class.java)

        registerAppInit(FlutterApp::class.java) // FlutterEngine
    }

    private fun initCrash() {
        CrashUtils.init { crashInfo ->
            Utils.logcat("CrashUtils", crashInfo.throwable.message.toString())
        }
    }

    private fun initEventBus() {
        EventBusHelper
            .addIndex(MyLibEventBusIndex())
            .addIndex(MyEventEventBusIndex())
            .init()
    }

    companion object {

        internal const val TRACK_APP = "App"
        internal const val TRACK_APP_HILT = "AppHilt"

        private const val COMMON_DEFERRED_MODULE = "CommonDeferred"
        private const val TASK_REQUIRED_DEFERRED = "common_required_deferred"
        private const val TASK_OPTIONAL_WARMUP = "common_optional_warmup"
        private const val CHECKSUM_ITEM_COUNT = 20_000

        /**
         * 登记两条轨道（`App` / `AppHilt`）完全一致的轻量延后门控示例任务。
         *
         * 只执行纯内存校验和与日志输出，不初始化 SDK、不做 IO 与睡眠，避免与首屏争抢主线程或重复初始化。
         */
        internal fun registerCommonDeferredGateTasks(orchestrator: StartupOrchestrator) {
            orchestrator.enqueue(
                StartupGateTask(
                    name = TASK_REQUIRED_DEFERRED,
                    moduleTag = COMMON_DEFERRED_MODULE,
                    allowTimeout = true,
                ) {
                    val checksum = (1..CHECKSUM_ITEM_COUNT).sumOf { index -> index.toLong() }
                    Utils.logcat("StartupGate", "必要延后任务已执行，checksum=$checksum")
                },
            )
            orchestrator.enqueue(
                StartupGateTask(
                    name = TASK_OPTIONAL_WARMUP,
                    moduleTag = COMMON_DEFERRED_MODULE,
                    allowTimeout = false,
                ) {
                    val checksum = (1..CHECKSUM_ITEM_COUNT).sumOf { index -> (index * index).toLong() }
                    Utils.logcat("StartupGate", "可选预热任务已执行，checksum=$checksum")
                },
            )
        }
    }
}
