package com.example.william.my.application.di

import android.app.Activity
import com.example.william.my.basic.basic_shared.di.SharedPageModule
import com.example.william.my.module.anim.di.ModuleAnimPageModule
import com.example.william.my.module.arch.di.ModuleArchPageModule
import com.example.william.my.module.async.di.ModuleAsyncPageModule
import com.example.william.my.module.bluetooth.di.ModuleBluetoothPageModule
import com.example.william.my.module.chart.di.ModuleChartPageModule
import com.example.william.my.module.component.di.ModuleComponentPageModule
import com.example.william.my.module.compose.di.ModuleComposePageModule
import com.example.william.my.module.database.di.ModuleDatabasePageModule
import com.example.william.my.module.di.di.ModuleDiPageModule
import com.example.william.my.module.event.di.ModuleEventPageModule
import com.example.william.my.module.feature.di.ModuleFeaturePageModule
import com.example.william.my.module.flutter.di.FlutterPageModule
import com.example.william.my.module.gpuimage.di.ModuleGpuimagePageModule
import com.example.william.my.module.graphics.di.ModuleGraphicsPageModule
import com.example.william.my.module.http.di.ModuleHttpPageModule
import com.example.william.my.module.image_loader.di.ModuleImageLoaderPageModule
import com.example.william.my.module.ipc.di.ModuleIpcPageModule
import com.example.william.my.module.jetpack.di.ModuleJetpackPageModule
import com.example.william.my.module.kotlin.di.ModuleKotlinPageModule
import com.example.william.my.module.markdown.di.ModuleMarkdownPageModule
import com.example.william.my.module.media.di.ModuleMediaPageModule
import com.example.william.my.module.ml.di.ModuleMlPageModule
import com.example.william.my.module.mqtt.di.ModuleMqttPageModule
import com.example.william.my.module.performance.di.ModulePerformancePageModule
import com.example.william.my.module.reactive.di.ModuleReactivePageModule
import com.example.william.my.module.router.RouterPageModule
import com.example.william.my.module.sample.di.ModuleSamplePageModule
import com.example.william.my.module.scheduler.di.ModuleSchedulerPageModule
import com.example.william.my.module.security.di.ModuleSecurityPageModule
import com.example.william.my.module.socket.di.ModuleSocketPageModule
import com.example.william.my.module.sse.di.ModuleSsePageModule
import com.example.william.my.module.storage.di.ModuleStoragePageModule
import com.example.william.my.module.systemservice.di.ModuleSystemServicePageModule
import com.example.william.my.module.tab.di.ModuleTabPageModule
import com.example.william.my.module.widget.di.ModuleWidgetPageModule
import com.example.william.my.module.widget_custom.di.ModuleWidgetCustomPageModule
import com.example.william.my.module.widget_thirdparty.di.ModuleWidgetThirdpartyPageModule
import dagger.multibindings.StringKey
import java.lang.reflect.Modifier

/**
 * 全站页面路由提供方。
 *
 * 直接复用各模块 `XxxPageModule` 已声明的 `@Provides @IntoMap @StringKey` 无参方法汇总路由，
 * 与 Hilt Map Multibinding 共用同一份模块声明，避免手工维护第二份 RouterPath → Activity 映射表。
 */
object AppPageRoutesProvider {

    internal val defaultModules: List<Any> = listOf(
        SharedPageModule,
        ModuleAnimPageModule,
        ModuleArchPageModule,
        ModuleAsyncPageModule,
        ModuleBluetoothPageModule,
        ModuleChartPageModule,
        ModuleComponentPageModule,
        ModuleComposePageModule,
        ModuleDatabasePageModule,
        ModuleDiPageModule,
        ModuleEventPageModule,
        ModuleFeaturePageModule,
        FlutterPageModule,
        ModuleGpuimagePageModule,
        ModuleGraphicsPageModule,
        ModuleHttpPageModule,
        ModuleImageLoaderPageModule,
        ModuleIpcPageModule,
        ModuleJetpackPageModule,
        ModuleKotlinPageModule,
        ModuleMarkdownPageModule,
        ModuleMediaPageModule,
        ModuleMlPageModule,
        ModuleMqttPageModule,
        ModulePerformancePageModule,
        ModuleReactivePageModule,
        RouterPageModule,
        ModuleSamplePageModule,
        ModuleSchedulerPageModule,
        ModuleSecurityPageModule,
        ModuleSocketPageModule,
        ModuleSsePageModule,
        ModuleStoragePageModule,
        ModuleSystemServicePageModule,
        ModuleTabPageModule,
        ModuleWidgetPageModule,
        ModuleWidgetCustomPageModule,
        ModuleWidgetThirdpartyPageModule,
    )

    /**
     * 汇总各 PageModule 的路由键值对。
     *
     * 模块内按方法名排序保证结果稳定；遇到重复路由 Key 立即抛错，与 Hilt Map Multibinding 冲突即失败契约一致。
     */
    @Suppress("UNCHECKED_CAST")
    internal fun collectRoutes(
        modules: List<Any> = defaultModules,
    ): Map<String, Class<out Activity>> {
        val routes = LinkedHashMap<String, Class<out Activity>>()
        for (module in modules) {
            val routeMethods = module.javaClass.declaredMethods
                .filter { method -> method.getAnnotation(StringKey::class.java) != null }
                .sortedBy { it.name }
            for (method in routeMethods) {
                require(method.parameterCount == 0) {
                    "路由提供方法须为无参方法：${method.declaringClass.simpleName}.${method.name}"
                }
                val key = checkNotNull(method.getAnnotation(StringKey::class.java)).value
                val target = if (Modifier.isStatic(method.modifiers)) null else module
                val activityClass = method.invoke(target) as Class<out Activity>
                require(routes.put(key, activityClass) == null) { "存在重复的路由 Key：$key" }
            }
        }
        return routes
    }
}
