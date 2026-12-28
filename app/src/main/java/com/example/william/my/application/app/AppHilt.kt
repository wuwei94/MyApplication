package com.example.william.my.application.app

import android.app.Activity
import android.app.Application
import android.os.Process
import androidx.work.Configuration
import com.example.william.my.application.app.App.Companion.registerCommonDeferredGateTasks
import com.example.william.my.basic.basic_shared.navigator.AppPageRegistry
import com.example.william.my.basic.basic_shared.navigator.PageInterceptor
import com.example.william.my.basic.basic_sync.work.SyncWorkerFactory
import com.example.william.my.core.base.app.hilt.interfaces.IAppInit
import com.example.william.my.core.base.app.hilt.qualifier.AppInit
import com.example.william.my.core.base.app.hilt.qualifier.ArchInit
import com.example.william.my.core.base.app.hilt.qualifier.BaseInit
import com.example.william.my.core.base.app.hilt.qualifier.EventInit
import com.example.william.my.core.base.app.hilt.qualifier.FlutterInit
import com.example.william.my.core.base.app.hilt.qualifier.WidgetThirdpartyInit
import com.example.william.my.core.base.startup.StartupOrchestrator
import com.example.william.my.core.base.startup.StartupTaskPhase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Hilt 应用入口 Application。
 *
 * 通过 Hilt 注入各模块的 IAppInit 实现，并在 onCreate 中依次执行初始化。
 * 实现 [Configuration.Provider]，为 WorkManager 提供 [SyncWorkerFactory]，
 * 同时覆盖 `@HiltWorker` 与 ServiceLocator 两条 Worker 装配路径。
 */
@HiltAndroidApp
class AppHilt :
    Application(),
    Configuration.Provider {

    @BaseInit
    @Inject
    lateinit var baseInit: IAppInit

    @AppInit
    @Inject
    lateinit var appInit: IAppInit

    @EventInit
    @Inject
    lateinit var eventInit: IAppInit

    @ArchInit
    @Inject
    lateinit var archInit: IAppInit

    @WidgetThirdpartyInit
    @Inject
    lateinit var widgetThirdpartyInit: IAppInit

    @FlutterInit
    @Inject
    lateinit var flutterInit: IAppInit

    @Inject
    lateinit var syncWorkerFactory: SyncWorkerFactory

    @Inject
    lateinit var pageRoutes: Map<String, @JvmSuppressWildcards Class<out Activity>>

    @Inject
    lateinit var pageInterceptors: Set<@JvmSuppressWildcards PageInterceptor>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(syncWorkerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        val orchestrator = StartupOrchestrator.shared
        val store = orchestrator.metricsStore
        store.resetForTrack(
            trackName = App.TRACK_APP_HILT,
            gateEnabled = true,
            processStartMs = Process.getStartElapsedRealtime(),
        )
        orchestrator.start()
        registerCommonDeferredGateTasks(orchestrator)

        store.measureSync(
            moduleTag = App.TRACK_APP_HILT,
            taskName = "AppPageRegistry.registerAll",
            phase = StartupTaskPhase.ROUTE_REGISTER,
        ) {
            AppPageRegistry.registerAll(pageRoutes)
        }
        store.measureSync(
            moduleTag = App.TRACK_APP_HILT,
            taskName = "AppPageRegistry.addInterceptor",
            phase = StartupTaskPhase.ROUTE_REGISTER,
        ) {
            pageInterceptors.forEach(AppPageRegistry::addInterceptor)
        }

        measureIAppInit("baseInit", baseInit)

        measureIAppInit("appInit", appInit)

        measureIAppInit("eventInit", eventInit)
        measureIAppInit("archInit", archInit)
        measureIAppInit("widgetThirdpartyInit", widgetThirdpartyInit)

        store.measureSync(
            moduleTag = flutterInit.javaClass.simpleName,
            taskName = "flutterInit.init()",
            phase = StartupTaskPhase.MODULE_INIT,
        ) {
            flutterInit.init(this) // FlutterEngine
        }
    }

    private fun measureIAppInit(tag: String, init: IAppInit) {
        StartupOrchestrator.sharedMetricsStore.measureSync(
            moduleTag = init.javaClass.simpleName,
            taskName = "$tag.init()",
            phase = StartupTaskPhase.MODULE_INIT,
        ) {
            init.init(this)
        }
    }
}
