# Android 性能优化指南与实战手册

> 本文档系统性梳理 Android 移动端性能优化的核心维度、底层原理、治理手段与工具链，并与工程中的交互式性能演示示例（`modules/module_performance`）相互映射。

---

## 性能优化全景图

```
                       ┌───────────────────────────────┐
                       │     Android 性能优化体系       │
                       └──────────────┬────────────────┘
                                      │
       ┌──────────────┬───────────────┼───────────────┬──────────────┐
       ▼              ▼               ▼               ▼              ▼
┌────────────┐ ┌────────────┐ ┌───────────────┐ ┌────────────┐ ┌────────────┐
│  内存优化  │ │ 渲染与流畅 │ │ 线程与并发调度 │ │  启动优化  │ │ 网络与存储 │
│ (Memory)   │ │  (Render)  │ │ (Concurrency) │ │ (Startup)  │ │ (I/O & Net)│
└────────────┘ └────────────┘ └───────────────┘ └────────────┘ └────────────┘
```

---

## 一、内存优化与内存抖动治理

内存优化是保障 App 稳定运行（避免 OOM 崩溃与 GC 卡顿）的关键。

### 1. 内存抖动治理（Memory Churn & Object Pool）
- **问题本质**：在高频场景（如 `onDraw`、`onTouchEvent`、`RecyclerView` 滑动、高频数据解析）中短时间内大量创建临时小对象，迅速耗尽年轻代 Eden 区，触发高频垃圾回收（`GC_CONCURRENT` / `GC_FOR_ALLOC`）。GC 会导致主线程短暂挂起（Stop-The-World），造成掉帧和卡顿。
- **治理方案**：引入对象池机制（`Pools.SimplePool` / `Pools.SynchronizedPool`），实现类似 `Message.obtain()` 的复用与零分配（Zero Allocation）。
- **避坑准则**：
  1. 归还对象前必须调用 `reset()` 清理字段，防止脏数据与隐式内存泄漏；
  2. 避免 Double-Release（重复归还同一个对象）；
  3. 仅对高频、短生命周期对象使用对象池，低频对象无须池化。

### 2. 轻量级数据结构选型（SparseArray vs HashMap）
- **问题本质**：`HashMap<Integer, Object>` 每个键值对均包装为一个 `Map.Entry`（或 `Node`）对象，且基本类型 `int` 会强制装箱为 `Integer`，带来额外的内存头开销、引用指针与对象碎片。
- **治理方案**：对于 Key 为整型（`int` / `long`）且数据量适中（通常 $< 1000$ 条）的场景，采用 `SparseArray`、`SparseIntArray`、`LongSparseArray` 或 `ArrayMap`。
  - `SparseArray` 使用双数组结构（`int[] mKeys` + `Object[] mValues`），节省约 50%~80% 内存；
  - 拥有 `DELETED` 延迟压缩机制，在 `remove()` 时不立即触发数组拷贝，只在下次扩容/插入时集中执行 `gc()` 压缩。

### 3. Bitmap 内存与采样率优化（Image & Bitmap Management）
- **内存公式**：$\text{内存占用} = \text{宽} \times \text{高} \times \text{单像素字节数}$（例如 $4000 \times 3000$ 的 ARGB_8888 原图占用 $4000 \times 3000 \times 4 \approx 48\text{ MB}$）。
- **治理方案**：
  1. **尺寸预检**：设置 `BitmapFactory.Options.inJustDecodeBounds = true`，0 内存开销解析图片宽高与类型；
  2. **动态采样率**：根据目标 View 尺寸计算 `inSampleSize`（为 2 的幂次方），例如 `inSampleSize = 4` 时内存直接降为原图的 $1/16$；
  3. **色彩格式优化**：针对不含 Alpha 透明通道的大图/背景图，使用 `RGB_565`（2 字节/像素），内存直接减少 50%；Android 8.0+ 推荐 `HARDWARE` 格式直接存入 GPU 显存；
  4. **内存复用（inBitmap）**：重用既有 Bitmap 的物理内存缓冲区，消除解码时的内存分配与碎片；
  5. **跨进程安全**：禁止直接通过 Intent / Bundle 传递大 Bitmap（Binder 事务缓冲区上限仅 1MB，易触发 `TransactionTooLargeException`）。

### 4. 内存多级缓存（LRU & TTL 策略）
- **核心机制**：利用 `LruCache` 基于 `LinkedHashMap(accessOrder = true)` 的双向链表机制，维护最近最少使用顺序，当内存超过 `maxSize` 时自动触发 `trimToSize` 淘汰旧节点。
- **最佳实践**：封装携带时间戳的 `CacheEntry` 支持 TTL（Time-To-Live）时效控制，在获取时主动判定是否过期并触发异步回源更新。
- **示例源码**：[`LruCacheActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/LruCacheActivity.kt)（路由：`/Performance/LruCache`）

---

## 二、UI 渲染与流畅度优化

保障 UI 持续稳定在 60fps / 120fps，消除丢帧（Jank）与交互迟滞。

### 1. 列表差量计算与局部刷新（DiffUtil）
- **对比机制**：
  - `notifyDataSetChanged()`：全量失效，强制全部可见 Item 重新绑定 ViewHolder，无法触发局部更新动画，开销随数据量线性增长；
  - `DiffUtil`：基于 Myers 差分算法计算新旧数据集的最小差异集（$O(N + D^2)$），定向派发 `notifyItemRangeInserted` / `notifyItemRangeRemoved` / `notifyItemRangeChanged`；
  - 推荐结合 `ListAdapter` / `AsyncListDiffer` 将耗时的差量计算调度至后台子线程执行。
- **示例源码**：[`DiffUtilActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/DiffUtilActivity.kt)（路由：`/Performance/DiffUtil`）

### 2. 列表视图复用与模块化拆分（RecycledViewPool & ConcatAdapter）
- **跨列表共享视图池（RecycledViewPool）**：在 ViewPager2 多 Tab 或垂直列表嵌套横向列表时，多个 RecyclerView 共用同一个 `RecycledViewPool`，减少重复创建 ViewHolder 的性能与内存开销；
  - **示例源码**：[`RecycledViewPoolActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/RecycledViewPoolActivity.kt)（路由：`/Performance/RecycledViewPool`）
- **模块化列表组合（ConcatAdapter）**：替代单个包含数十种 ViewType 的臃肿 Adapter，将 Header、Banner、Feed 拆分为独立子 Adapter，开启 `setIsolateViewTypes(true)` 隔离类型并实现单模块独立增量局部刷新；
  - **示例源码**：[`ConcatAdapterActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/ConcatAdapterActivity.kt)（路由：`/Performance/ConcatAdapter`）

### 3. 布局层级与过度绘制（Overdraw）治理
- **扁平化层级**：优先使用 `ConstraintLayout` 替代多层嵌套的 `LinearLayout` / `RelativeLayout`，降低 Measure/Layout 的递归时间复杂度；
- **异步布局解析**：使用 `AsyncLayoutInflater` 在后台子线程异步反序列化复杂 XML 并反射实例化 View，避免主线程首帧或复杂弹窗阻塞；
- **组件复用与精简**：使用 `<include>` 复用组件，搭配 `<merge>` 标签消除多余根节点；
- **懒加载机制**：使用 `ViewStub` 承载低频/按需展示的视图（如网络错误重试页、空状态占位），避免冷启动与首次渲染时的无效解析；
- **过度绘制检查**：开启开发者选项中的“调试 GPU 过度绘制（Show GPU Overdraw）”，移除无意义的 `android:background`。
- **示例源码**：[`AsyncLayoutInflaterActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AsyncLayoutInflaterActivity.kt)（路由：`/Performance/AsyncLayoutInflater`）

---

## 三、线程与协程调度优化

合理分配计算与 I/O 资源，避免主线程阻塞与线程池过度竞争。

### 1. 协程 Dispatcher 隔离与适用边界
| 调度器 | 线程池特征 | 适合任务类型 | 避坑准则 |
|-------|----------|------------|---------|
| `Dispatchers.Main` | 单线程（UI 主线程） | UI 渲染、轻量数据流绑定 | 严禁执行耗时计算或同步 I/O |
| `Dispatchers.IO` | 弹性线程池（上限 64 或 CPU 核数） | 网络请求、磁盘文件、数据库读写 | 避免执行高并发纯 CPU 运算，防止线程暴增 |
| `Dispatchers.Default` | 固定核心数（等于 CPU 核心数） | 复杂计算、数据排序、JSON 解析 | 避免在其中执行阻塞式 I/O |

### 2. withContext 切换开销与并发加速
- 频繁跨线程 `withContext` 会引入线程上下文切换与 Continuation 对象封装开销（平均单次约数微秒级）；
- 对多个独立 I/O 请求使用 `async` / `launch` 并行发起，大幅缩减端到端总耗时。

---

## 四、启动优化（App Startup & AnchorTask）

缩短冷启动时间，降低从点击桌面图标到首帧可交互的时间（TTID / TTFD）。

1. **ContentProvider 初始化收敛（Jetpack App Startup）**：
   - 使用 Jetpack `androidx.startup`（App Startup）将多个 SDK 的初始化聚合至单一 `InitializationProvider`，消除多 Provider 的 IPC/Binder 启动开销；
   - 依据 `dependencies()` 拓扑排序在主线程自动按序拉起轻量级组件；
   - 支持通过 `AppInitializer.initializeComponent` 进行手动按需延迟加载。
   - **示例源码**：[`AppStartupActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AppStartupActivity.kt)（路由：`/Performance/AppStartup`）
2. **多线程并发 DAG 编排与锚点卡点（AnchorTask）**：
   - 大型 App 启动涉及数十个 SDK，纯主线程串行初始化会导致首屏严重卡顿；
   - 构建有向无环图（DAG），利用入度计数在依赖就绪后自动将任务分发至后台线程池并发执行；
   - **Anchor（锚点）机制**：利用 `CountDownLatch` 等并发原语仅阻塞主线程等待标记为 `IAnchorTask` 的核心任务（如关键用户配置、核心推送通道），非关键任务（如 APM 监控上报）在后台持续并行，大幅缩短主线程阻塞时间。
   - **示例源码**：[`AnchorTaskActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AnchorTaskActivity.kt)（路由：`/Performance/AnchorTask`）
3. **主线程空闲调度（IdleHandler）**：
   - 依赖主界面的次要 SDK 放入 `IdleHandler.queueIdle()` 在主线程 MessageQueue 空闲时触发延迟执行。
   - **示例源码**：[`IdleHandlerActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/IdleHandlerActivity.kt)（路由：`/Performance/IdleHandler`）
4. **视觉障眼法**：配置 WindowBackground 占位主题（Splash Theme），消除启动白屏/黑屏等待感。
5. **首屏内容布局门控与异步服务门闩（StartupOrchestrator / StartupServiceLatch）**：
   - 内核位于 `basic_lib` 的 `core/base/startup/` 包，手动轨 `App` 与 Hilt 轨 `AppHilt` 双轨 100% 对等接入同一进程级 `StartupOrchestrator` 与 `StartupMetricsStore`（`StateFlow` SSOT），各自记录模块初始化细分耗时并登记同一组轻量延后门控示例任务（1 个 `allowTimeout = true` 必要任务 + 1 个 `allowTimeout = false` 可选预热任务）；
   - **首屏 Layout-Ready 与 5s 超时竞速**：默认开启门控（`EXTRA_STARTUP_GATE_ENABLED = true`），`DirectoryActivity` 通过 `FragmentLifecycleCallbacks` + 一次性 `doOnNextLayout` + `view.post` + `Lifecycle.State.STARTED` 在首屏列表真实布局完成后幂等触发 `onContentLaidOut()` 取消 5s 超时并放行全部任务，紧邻调用 `reportFullyDrawn()` 记录 TTFD 里程碑；
   - **超时降级与对照组直通**：5s 超时先到时进入 `TIMED_OUT`，仅放行 `allowTimeout = true` 的必要任务，可选预热继续等首屏升级 `CONTENT_LAID_OUT` 后放行；Benchmark 传入 `EXTRA_STARTUP_GATE_ENABLED = false` 时走 `releaseWithoutGate()` 立即放行全部任务，仍照常记录布局与 `reportFullyDrawn` 里程碑；
   - **`CompletableDeferred` 服务门闩**：`StartupServiceLatch` 提供纯挂起 `await()`、`complete()` 多协程同时唤醒、`completeExceptionally()` 异常广播与单等待者取消隔离能力；
   - **示例源码**：[`StartupGateActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/StartupGateActivity.kt)（路由：`/Performance/StartupGate`）、[`StartupMetricsActivity.kt`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/StartupMetricsActivity.kt)（路由：`/Performance/StartupMetrics`）

---

## 五、网络与存储性能优化

### 1. 网络请求优化
- **连接复用**：配置 OkHttp `ConnectionPool` 实现 TCP/TLS 连接复用，减少握手耗时；
- **协议升级**：支持 HTTP/2 与 HTTP/3 (QUIC)，享受多路复用与头部压缩；
- **数据压缩与精简**：启用 GZIP / Brotli 压缩，移除冗余字段，采用 Protocol Buffers 替代庞大的 JSON。

### 2. 本地存储优化
- **淘汰 SharedPreferences**：避免 SP 的同步 `commit()` 阻塞主线程与 `apply()` 带来的隐式 ANR 风险；
- **采用现代化存储**：
  - 轻量同步键值对：采用 **MMKV**（基于 `mmap` 内存映射，读写速度提升数十倍）；
  - 非结构化偏好 / 配置对象：采用 **Jetpack DataStore**（Preferences 自由键值或 Proto schema，Flow 响应式观察）；
  - 多实体 / 查询 / 关系 / 列表 SSOT：采用 **Room**（类型安全 DAO、事务与表变更 Flow）。

---

## 六、性能检测与分析工具链

| 工具 | 适用场景 | 关键关注指标 |
|-----|---------|-------------|
| **Android Studio Profiler** | 开发期综合性能分析 | Heap Dump 内存泄漏、CPU 耗时火焰图、网络 Payload 监控 |
| **Perfetto / Systrace** | 深度系统级追踪 | Choreographer 掉帧原因、主线程阻塞时长、锁竞争分析 |
| **Layout Inspector** | 布局结构与重绘检查 | 布局层级深度、Compose 重组次数（Recomposition count） |
| **LeakCanary** | 内存泄漏检测 | 自动检测 Activity / Fragment / View 泄漏并输出引用链 |
| **StrictMode** | 严苛模式违规告警 | 主线程读写磁盘、网络请求、SQLite 违规操作拦截 |

---

## 七、工程内交互式性能演示速查表

在项目中可通过 `PerformanceMainActivity`（路由 `/Performance/Main`）直达以下性能实战演示：

| 演示功能 | 对应 Activity | 路由路径 | 核心演示与写法内容 |
|---------|--------------|---------|-------------------|
| **ContentProvider 聚合启动** | [`AppStartupActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AppStartupActivity.kt) | `/Performance/AppStartup` | Jetpack App Startup 的 `InitializationProvider` 单 Provider 聚合与拓扑排序 |
| **DAG 并发编排与锚点卡点** | [`AnchorTaskActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AnchorTaskActivity.kt) | `/Performance/AnchorTask` | 多线程并发 DAG 启动编排、入度解算与 `CountDownLatch` 锚点卡点等待 |
| **列表局部差量刷新** | [`DiffUtilActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/DiffUtilActivity.kt) | `/Performance/DiffUtil` | `DiffUtil.Callback` 差量计算、定向更新与 Payload 细粒度局部刷新写法 |
| **多级内存缓存设计** | [`LruCacheActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/LruCacheActivity.kt) | `/Performance/LruCache` | Cache-Aside 回源读取模式、容量超出自动淘汰与 `entryRemoved` 监听 |
| **主线程空闲调度** | [`IdleHandlerActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/IdleHandlerActivity.kt) | `/Performance/IdleHandler` | `IdleHandler` 单次/持续空闲监听、生命周期注销与次要任务延迟初始化 |
| **首屏门控与服务门闩** | [`StartupGateActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/StartupGateActivity.kt) | `/Performance/StartupGate` | Layout-Ready 与 5s 超时竞速、`allowTimeout` 分级放行、`CompletableDeferred` 服务门闩多协程唤醒/异常传播/取消隔离 |
| **双轨启动耗时统计** | [`StartupMetricsActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/StartupMetricsActivity.kt) | `/Performance/StartupMetrics` | 订阅进程级 `StateFlow` 展示 App/AppHilt 双轨模块细分耗时、Layout-Ready 与 `reportFullyDrawn` 偏移及基准指引 |
| **异步布局解析预加载** | [`AsyncLayoutInflaterActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/AsyncLayoutInflaterActivity.kt) | `/Performance/AsyncLayoutInflater` | `AsyncLayoutInflater` 后台异步解析 XML、主线程回调挂载与视图预加载池模式 |
| **跨列表共享视图池** | [`RecycledViewPoolActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/RecycledViewPoolActivity.kt) | `/Performance/RecycledViewPool` | `RecycledViewPool` 跨 Tab/嵌套列表共用 ViewHolder 缓存池与容量扩容 |
| **多模块列表拼装与隔离** | [`ConcatAdapterActivity`](../../modules/module_performance/src/main/java/com/example/william/my/module/performance/activity/ConcatAdapterActivity.kt) | `/Performance/ConcatAdapter` | `ConcatAdapter` 多 Adapter 拼装、`isolateViewTypes` 类型隔离与单模块独立局部刷新 |

---

## 八、基准度量与运行时监控（Macrobenchmark / JankStats / Tracing）

现代性能工程化将优化从"凭感觉猜测"转为"基于量化数据验证"的闭环。

### 1. Macrobenchmark 与 Baseline Profile（基线配置文件） 【已落地】

#### 原理与价值
* **AOT 编译优化**：Android 运行时（ART）在应用安装或空闲时通过 Profile 引导预编译热点方法；
* **收益**：冷启动提速 **30% 以上**，初次进入页面免去 JIT 解释器编译开销，滑动列表掉帧率显著下降。

#### 落地结构 (`benchmarks` 模块)
独立测试工程 `:benchmarks`，声明：
```kotlin
// benchmarks/build.gradle.kts
plugins {
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.nowinandroid.android.test)
}

android {
    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}
```

#### 两大核心基准测试
1. **启动性能基准（`StartupBenchmark`）`【已落地】`**：
   提供「首屏门控开（`EXTRA_STARTUP_GATE_ENABLED = true`）/ 关（`false`）」×「`CompilationMode.None()`（无优化冷启动）/ `Partial()`（加载 Baseline Profile）」共 4 组对照用例（每组 5 次冷启动迭代）。被测包名统一从插桩参数 `androidx.benchmark.targetPackageName` 读取（由 Baseline Profile Gradle 插件按被测 APK 自动注入，手动 `am instrument` 时需自行 `-e` 传入）。由于 `startActivityAndWait` 底层走 `am start -W` 只等首帧系统启动完成，测量块内继续用 UiAutomator 等待首页目录条目「UI 交互」出现并 `waitForIdle()`，确保测量窗口覆盖 `reportFullyDrawn()`，同时产出 `timeToInitialDisplayMs`（TTID）与 `timeToFullDisplayMs`（TTFD）：
   ```kotlin
   benchmarkRule.measureRepeated(
       packageName = targetPackageName(), // InstrumentationRegistry.getArguments().getString("androidx.benchmark.targetPackageName")
       metrics = listOf(StartupTimingMetric()),
       compilationMode = compilationMode,
       iterations = 5,
       startupMode = StartupMode.COLD,
   ) {
       val uiDevice = device
       pressHome()
       startActivityAndWait { intent ->
           intent.putExtra("startup_gate_enabled", gateEnabled)
       }
       checkNotNull(uiDevice.wait(Until.findObject(By.text("UI 交互")), 10_000L))
       uiDevice.waitForIdle()
   }
   ```
2. **列表滑动基准（`ScrollBenchmark`）`【已落地】`**：
   通过 UI Automator 模拟列表连续快速滑动，测量 `FrameTimingMetric`，输出 50th、90th、99th 百分位帧耗时与掉帧比例。被测包名同样统一改为读取注入的 `targetPackageName`（滑动逻辑保持不变）。

#### 真机精准执行命令（连接真机并开启 USB 调试）
- `:benchmarks` 在 `defaultConfig` 配置了 `missingDimensionStrategy("contentType", "prod")`，定向匹配 `:app` 的 `prod` flavor（`prodBenchmarkRelease` / `prodNonMinifiedRelease`），避免不声明 flavor 时解析目标 APK 出现 `demo`/`prod` 二义性；所有命令统一带 `-PenableFlutter=false`，并用 `-Pandroid.testInstrumentationRunnerArguments.class=...` 精准指定测试类。
- **门控开/关冷启动对照（`benchmarkRelease` 变体）**：
  ```bash
  ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.StartupBenchmark
  ```
- **列表滑动对照（`benchmarkRelease` 变体）**：
  ```bash
  ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.ScrollBenchmark
  ```
- **Baseline Profile 采集（`benchmarkRelease` 变体，产物拉回 `benchmarks/build/outputs/`）**：
  ```bash
  ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator
  ```
- **Baseline Profile 一键收集（`nonMinifiedRelease` 变体，插件自动执行并汇总到 `benchmarks/build/intermediates/baselineprofiles/`；非混淆对照也可直接用 `connectedNonMinifiedReleaseAndroidTest` 跑任意基准类）**：
  ```bash
  ./gradlew :benchmarks:collectNonMinifiedReleaseBaselineProfile -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator
  ```
- **Baseline Profile 生效与报告汇总**：将主规则合入 `app/src/main/generated/baselineProfiles/baseline-prof.txt`（consumer 插件默认读取 `generated/baselineProfiles` 目录）后重新打包 Release 即可随包生效；跑完基准后执行 `./tools/benchmark-report.py`（默认递归扫描 `**/build/outputs/**/benchmarkData.json`）即可汇总生成可读 Markdown 报告。

### 2. JankStats 运行时掉帧监控闭环 【部分落地】

Macrobenchmark 适用于发布前压测，而 **JankStats** 负责应用在真实环境下的运行时掉帧持续观测。

* **逐帧回调采集 `【已落地】`**：`JankStats.createAndTrack(window, frameListener)`，在后台线程逐帧计算渲染耗时是否超出预期显示周期（16ms / 8.3ms）；
* **UI 状态归因（`PerformanceMetricsState`）`【已落地】`**：
  仅记录掉帧没有意义，关键是知道"掉帧时用户在哪个页面、处于什么状态"：
  ```kotlin
  // 在用户交互区注入上下文状态
  metricsStateHolder.state?.putState("Screen", "JankStatsActivity")
  metricsStateHolder.state?.putState("ScrollState", "Flinging")
  ```
  掉帧发生时，`FrameData` 中会携带上述上下文键值对，直接输出到卡顿日志，快速归因。

#### `TrackDisposableJank` 标准化 Composable 容器 【演进规划 - 待落地】
* **现状痛点**：在 Compose 中手工调用 `putState` / `removeState` 容易因未配对执行或缺少生命周期解绑而产生状态残留（如页面已跳出，但其状态依旧附带在后续帧上）；
* **设计规范**：参考 NiA 封装通用的生命周期感知 Composable：
  ```kotlin
  @Composable
  fun TrackDisposableJank(
      stateHolder: StateHolder,
      stateKey: String,
      stateValue: String,
      content: @Composable () -> Unit
  ) {
      DisposableEffect(stateHolder, stateKey, stateValue) {
          val state = stateHolder.state
          state?.putState(stateKey, stateValue)
          onDispose {
              state?.removeState(stateKey)
          }
      }
      content()
  }
  ```
* **落地价值**：使业务界面仅需包裹根布局即可自动绑定当前路由与滚动状态，并在退出或切换时自动清理，杜绝状态污染。

### 3. AndroidX Tracing 与 Perfetto 联动 【已落地】

在关键代码路径注入 Trace Section：
```kotlin
trace("JankStatsDemo:heavyWork") {
    // 耗时计算逻辑
}
```
结合 Compose 的 `runtime-tracing`，系统追踪工具（Perfetto / Android Studio Profiler）能精确展开带有业务方法名、UI 节点与卡顿帧的泳道图，彻底消除无源码调试的猜测。
