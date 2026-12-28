package com.example.william.my.basic.basic_shared.category

import android.os.Bundle
import android.view.View
import androidx.core.view.doOnNextLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.william.my.basic.basic_shared.router.activity.RouterRecyclerActivity
import com.example.william.my.basic.basic_shared.router.fragment.RouterRecyclerFragment
import com.example.william.my.basic.basic_shared.router.item.RouterItem
import com.example.william.my.basic.basic_shared.router.path.RouterPath
import com.example.william.my.core.base.startup.EXTRA_STARTUP_GATE_ENABLED
import com.example.william.my.core.base.startup.StartupOrchestrator

/**
 * 目录页面 — 按技术领域分组展示所有模块
 *
 * 分类维度：
 * - 一级：技术领域（横向对比），定义集中在 [Category]，本页按枚举顺序生成入口
 * - 二级：技术来源或主题（同一能力的不同实现按来源分组，不同技术点按主题分组）
 *
 * 归类规则：Jetpack 组件有明确主题时归入对应主题模块，无主题架构组件才进 module_jetpack，
 * 详见 docs/01-rules/structure.md#分类判据与模块边界。
 */
class DirectoryActivity : RouterRecyclerActivity() {

    private val gateEnabled: Boolean by lazy { intent.getBooleanExtra(EXTRA_STARTUP_GATE_ENABLED, true) }

    private var milestoneReported = false

    private val fragmentLifecycleCallback = object : FragmentManager.FragmentLifecycleCallbacks() {
        override fun onFragmentViewCreated(
            fm: FragmentManager,
            fragment: Fragment,
            view: View,
            savedInstanceState: Bundle?,
        ) {
            super.onFragmentViewCreated(fm, fragment, view, savedInstanceState)
            if (fragment is RouterRecyclerFragment) {
                observeFragmentLayoutReady(fragment, view)
            }
        }
    }

    override fun initView(savedInstanceState: Bundle?) {
        // 先注册再 super.initView 内提交 Fragment 事务，避免错过首次 onViewCreated 回调
        supportFragmentManager.registerFragmentLifecycleCallbacks(fragmentLifecycleCallback, false)
        super.initView(savedInstanceState)

        val orchestrator = StartupOrchestrator.shared
        orchestrator.metricsStore.markGateEnabled(gateEnabled)
        orchestrator.start()
        if (!gateEnabled) {
            orchestrator.releaseWithoutGate()
        }
    }

    override fun onDestroy() {
        supportFragmentManager.unregisterFragmentLifecycleCallbacks(fragmentLifecycleCallback)
        super.onDestroy()
    }

    override fun buildRouter(): ArrayList<RouterItem> = ArrayList(
        Category.entries.map { createCategoryItem(it.title, it.id) },
    )

    private fun createCategoryItem(title: String, category: String): RouterItem = RouterItem(title, RouterPath.Category_Main, hashMapOf("category" to category))

    private fun observeFragmentLayoutReady(fragment: RouterRecyclerFragment, view: View) {
        // doOnNextLayout 保证首次 measure/layout 完成；post 再推到主线程消息队列尾部，避免在 layout 过程中做状态变更
        view.doOnNextLayout { target ->
            target.post {
                val owner = fragment.viewLifecycleOwnerLiveData.value
                if (!fragment.isAdded || owner == null) return@post
                if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    reportFirstFrameMilestones(fragment, target)
                } else {
                    observeStartOnce(fragment, target, owner.lifecycle)
                }
            }
        }
    }

    private fun observeStartOnce(fragment: RouterRecyclerFragment, target: View, lifecycle: Lifecycle) {
        lifecycle.addObserver(
            object : LifecycleEventObserver {
                override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                    if (event == Lifecycle.Event.ON_START) {
                        lifecycle.removeObserver(this)
                        reportFirstFrameMilestones(fragment, target)
                    } else if (event == Lifecycle.Event.ON_DESTROY) {
                        lifecycle.removeObserver(this)
                    }
                }
            },
        )
    }

    private fun reportFirstFrameMilestones(fragment: RouterRecyclerFragment, target: View) {
        if (milestoneReported || !fragment.isAdded || fragment.view !== target) return
        milestoneReported = true

        val orchestrator = StartupOrchestrator.shared
        val store = orchestrator.metricsStore
        store.markLayoutReady()
        if (gateEnabled) {
            orchestrator.onContentLaidOut()
        } else {
            orchestrator.releaseWithoutGate()
        }
        // 紧邻 reportFullyDrawn 记录里程碑，供统计页对齐系统 TTFD 口径
        reportFullyDrawn()
        store.markFullyDrawn()
    }
}
