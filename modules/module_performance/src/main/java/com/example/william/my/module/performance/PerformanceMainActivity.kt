package com.example.william.my.module.performance

import com.example.william.my.basic.basic_shared.router.activity.RouterRecyclerActivity
import com.example.william.my.basic.basic_shared.router.item.RouterItem
import com.example.william.my.basic.basic_shared.router.path.RouterPath

/**
 * 性能模块入口 — 导航到启动优化、DiffUtil、JankStats、RecycledViewPool 等示例页面。
 *
 * 展示启动优化、DiffUtil、异步加载等性能优化方案的示例列表。
 */
class PerformanceMainActivity : RouterRecyclerActivity() {

    override fun buildRouter(): ArrayList<RouterItem> {
        val routerItems: ArrayList<RouterItem> = arrayListOf()

        // 1. 启动与初始化优化
        routerItems.add(RouterItem("── 启动与初始化优化 ──", ""))
        routerItems.add(RouterItem("ContentProvider 自动初始化（时序机制与多 Provider 耗时分析）", RouterPath.Performance.ContentProvider))
        routerItems.add(RouterItem("App Startup（InitializationProvider 聚合与 DAG 拓扑排序）", RouterPath.Performance.AppStartup))
        routerItems.add(RouterItem("AnchorTask（多线程并发 DAG 编排与主线程锚点等待）", RouterPath.Performance.AnchorTask))
        routerItems.add(RouterItem("Baseline Profiles（ART 预编译 AOT 加速与 ProfileInstaller）", RouterPath.Performance.BaselineProfiles))
        routerItems.add(RouterItem("IdleHandler 空闲调度（主线程延迟初始化）", RouterPath.Performance.IdleHandler))
        routerItems.add(RouterItem("启动门控演练（Layout-Ready + 5s 超时竞速与服务门闩）", RouterPath.Performance.StartupGate))
        routerItems.add(RouterItem("启动耗时与门控统计（双轨模块耗时与 TTID/TTFD 里程碑）", RouterPath.Performance.StartupMetrics))

        routerItems.add(RouterItem("", ""))

        // 2. 布局与渲染优化
        routerItems.add(RouterItem("── 布局与渲染优化 ──", ""))
        routerItems.add(RouterItem("AsyncLayoutInflater（异步布局解析与视图池预加载）", RouterPath.Performance.AsyncLayoutInflater))

        routerItems.add(RouterItem("", ""))

        // 3. 内存与列表优化
        routerItems.add(RouterItem("── 内存与列表优化 ──", ""))
        routerItems.add(RouterItem("LruCache 内存缓存（Cache-Aside 与容量淘汰）", RouterPath.Performance.LruCache))
        routerItems.add(RouterItem("ConcatAdapter（模块化列表组合与 ViewType 隔离）", RouterPath.Performance.ConcatAdapter))
        routerItems.add(RouterItem("RecycledViewPool（跨列表/Tab 共享视图池）", RouterPath.Performance.RecycledViewPool))
        routerItems.add(RouterItem("DiffUtil（列表差量计算与局部刷新）", RouterPath.Performance.DiffUtil))

        routerItems.add(RouterItem("", ""))

        // 4. 运行时监控闭环
        routerItems.add(RouterItem("── 运行时监控闭环 ──", ""))
        routerItems.add(RouterItem("JankStats + Trace（运行时卡顿采集与自定义 section）", RouterPath.Performance.JankStats))

        return routerItems
    }
}
