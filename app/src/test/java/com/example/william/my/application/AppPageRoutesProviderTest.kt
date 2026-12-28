package com.example.william.my.application

import android.app.Activity
import com.example.william.my.application.di.AppPageRoutesProvider
import com.example.william.my.basic.basic_shared.category.CategoryActivity
import com.example.william.my.basic.basic_shared.category.DirectoryActivity
import com.example.william.my.basic.basic_shared.navigator.AppPageRegistry
import com.example.william.my.basic.basic_shared.router.path.RouterPath
import com.example.william.my.module.arch.ArchMainActivity
import com.example.william.my.module.bluetooth.BluetoothMainActivity
import com.example.william.my.module.compose.ComposeMainActivity
import com.example.william.my.module.flutter.FlutterMainActivity
import com.example.william.my.module.http.okhttp.activity.OkHttpActivity
import com.example.william.my.module.performance.activity.StartupGateActivity
import com.example.william.my.module.performance.activity.StartupMetricsActivity
import com.example.william.my.module.router.custom_router.activity.CustomRouterTargetActivity
import dagger.multibindings.StringKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [AppPageRoutesProvider] 路由完整性单元测试。
 *
 * 验证手动版 Application 收集的路由与全部 PageModule 的 `@StringKey` 声明一致，
 * 注册到 [AppPageRegistry] 后可正常解析且不污染全局拦截器链。
 */
class AppPageRoutesProviderTest {

    @Test
    fun collectRoutes_defaultModules_matchesAllPageModuleDeclarations() {
        val routes = AppPageRoutesProvider.collectRoutes()

        assertEquals(EXPECTED_MODULE_COUNT, AppPageRoutesProvider.defaultModules.size)
        assertEquals(EXPECTED_MODULE_COUNT, AppPageRoutesProvider.defaultModules.distinct().size)
        assertEquals(EXPECTED_ROUTE_COUNT, routes.size)
        assertTrue(routes.values.all { Activity::class.java.isAssignableFrom(it) })

        for (module in AppPageRoutesProvider.defaultModules) {
            val routeMethods = module.javaClass.declaredMethods.filter { method ->
                method.getAnnotation(StringKey::class.java) != null
            }
            assertTrue("每个 PageModule 至少声明一条路由：${module.javaClass.simpleName}", routeMethods.isNotEmpty())
            for (method in routeMethods) {
                val key = checkNotNull(method.getAnnotation(StringKey::class.java)).value
                assertEquals("路由 $key 的映射 Activity 应与模块声明一致", method.invoke(module), routes[key])
            }
        }

        for ((path, activityClass) in expectedKeyRoutes) {
            assertEquals("关键入口路由 $path 应解析到声明的 Activity", activityClass, routes[path])
        }
    }

    @Test
    fun registerAll_collectedRoutes_populatesRegistryWithoutAddingInterceptors() {
        val interceptorsBefore = AppPageRegistry.getInterceptors()

        AppPageRegistry.registerAll(AppPageRoutesProvider.collectRoutes())

        for ((path, activityClass) in expectedKeyRoutes) {
            assertTrue("AppPageRegistry 应包含路由 $path", AppPageRegistry.contains(path))
            assertEquals(
                "AppPageRegistry 解析 $path 应命中目标 Activity",
                activityClass,
                AppPageRegistry.resolveActivity(path),
            )
        }
        assertEquals("注册路由不应改动全局拦截器列表", interceptorsBefore, AppPageRegistry.getInterceptors())
    }

    @Test
    fun collectRoutes_duplicatePathKeys_throwsIllegalArgumentException() {
        val thrown = try {
            AppPageRoutesProvider.collectRoutes(listOf(FirstDuplicateModule, SecondDuplicateModule))
            null
        } catch (e: IllegalArgumentException) {
            e
        }

        assertTrue("重复的路由 Key 应立即抛出 IllegalArgumentException", thrown is IllegalArgumentException)
    }

    object FirstDuplicateModule {
        @StringKey(DUPLICATE_TEST_KEY)
        fun provideFirstActivity(): Class<out Activity> = Activity::class.java
    }

    object SecondDuplicateModule {
        @StringKey(DUPLICATE_TEST_KEY)
        fun provideSecondActivity(): Class<out Activity> = Activity::class.java
    }

    companion object {
        private const val EXPECTED_MODULE_COUNT = 38
        private const val EXPECTED_ROUTE_COUNT = 271
        private const val DUPLICATE_TEST_KEY = "/test/duplicateRoute"

        private val expectedKeyRoutes: Map<String, Class<out Activity>> = mapOf(
            RouterPath.Directory_Main to DirectoryActivity::class.java,
            RouterPath.Category_Main to CategoryActivity::class.java,
            RouterPath.Arch.Main to ArchMainActivity::class.java,
            RouterPath.Bluetooth.Main to BluetoothMainActivity::class.java,
            RouterPath.Compose.Main to ComposeMainActivity::class.java,
            RouterPath.Http.OkHttp to OkHttpActivity::class.java,
            RouterPath.Performance.StartupGate to StartupGateActivity::class.java,
            RouterPath.Performance.StartupMetrics to StartupMetricsActivity::class.java,
            RouterPath.Router.CustomRouterTarget to CustomRouterTargetActivity::class.java,
            RouterPath.Flutter.Main to FlutterMainActivity::class.java,
        )
    }
}
