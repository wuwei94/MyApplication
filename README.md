# MyApplication — Android 个人技术栈沉淀工程

一个用于沉淀 Android 技术栈、源码阅读与跨端实践的个人学习工程。工程上采用 **Kotlin DSL + Version Catalogs + Convention Plugin**（参考 [Now in Android](https://github.com/android/nowinandroid) 结构）进行统一版本管理和组件化拆分；能力层覆盖 **MVP / MVVM / MVI**，并接入 **Jetpack Compose / Flutter** 双栈视图层，方便横向对比不同架构与 UI 方案。

---

## Highlights

- **工程化与规范**：Kotlin DSL + Version Catalogs + `build-logic` Convention Plugin（完全对齐 [Now in Android](https://github.com/android/nowinandroid)），多模块 Mermaid 依赖拓扑图自动化生成（`./gradlew generateModulesGraph`，该任务与项目隔离互斥，需附加 `-Dorg.gradle.isolated-projects=false`），Spotless + ktlint 统一代码规范格式化（`./gradlew spotlessApply`），Compose Compiler 稳定性配置（`compose_compiler_config.conf`）。
- **性能优化与基准测试**：Jetpack Macrobenchmark + Baseline Profile 基准配置文件体系，AOT 预编译冷启动提速（30%+）与列表防掉帧，DiffUtil 差量刷新、LRU 缓存、协程 Dispatcher 性能对比。
- **架构层**：MVP / MVVM / MVI 全覆盖，配套 `UseCase` + `Repository` + `ServiceLocator` 脚手架；落地 Now in Android 离线优先（Offline-First / SSOT）、响应式网络监听（`NetworkMonitor` + UI 离线横幅 / 在线自愈）与独立同步调度模块（`basic_sync`：`ServiceLocatorSyncWorker` 与 `HiltSyncWorker` 平行装配 + WorkManager + Proto DataStore 版本游标后台幂等增量拉取）。
- **网络层**：Volley / OkHttp / Retrofit / Retrofit Rx / Ktor / Flutter Dio / Flutter http / WebSocket / Netty / MQTT / NanoHTTPD。Ktor 固定使用 OkHttp Engine，覆盖异常、超时、Cookie、缓存、安全日志与扩展插件；Flutter Dio/http 的普通请求与 Retrofit 统一业务响应、`ServerResultException` 业务失败原因和 `1000–1004` 网络错误码。
- **持久层**：Room / ObjectBox + DataStore（Preferences / Proto）。
- **消息总线**：EventBus / RxEventBus / LiveEventBus / FlowEventBus 四种方案对比实现。
- **跨端**：Android Native + Flutter 双栈落地。Flutter 侧是独立的 Demo Catalog 子工程（`flutter/flutter_demo`，**15 个顶层分组 / 150 个叶子示例页**），覆盖布局与交互、状态管理、网络、蓝牙、存储、图片、动画、视频、端侧 ML、图表、Markdown 与引擎层特性；网络线为 Dio / package:http / WebSocket / MQTT，状态管理并列 Provider / GetX / Bloc / Riverpod。
- **Coroutines + Flow**：配合 `repeatOnLifecycle`、`DataStore`、`Paging`、`WorkManager` 等 Jetpack 组件实践。
- **自定义 View & 图表**：高斯模糊、裸眼 3D、跑马灯、无限滚动 ImageView、验证码控件等；MPAndroidChart 折线/柱状/饼图/雷达图与多图表全景看板联动。
- **Compose**：Navigation 2.8+ 类型安全导航与 Nav3、Edge-to-Edge 沉浸与 Insets 软键盘避让、Material 3 完整组件体系、手势/缩放/拖拽、SmartRefresh、Canvas 自绘贝塞尔折线/柱状/饼图/雷达图等多图表全景看板。

---

## Tech Stack

| Layer       | Tech |
|-------------|------|
| Language    | Kotlin |
| Build       | Gradle Kotlin DSL · Version Catalogs · Convention Plugin · Spotless (ktlint) |
| UI          | Android Views · Jetpack Compose · Material3 · Flutter |
| Charts      | MPAndroidChart · Compose Canvas · Flutter fl_chart |
| Architecture| MVP · MVVM · MVI · Compose MVI · Offline-First (SSOT) |
| DI          | Hilt · Koin |
| Navigation  | ARouter · Navigation Component |
| Network     | OkHttp · Retrofit · Ktor · Volley · WebSocket · Netty · MQTT · Bluetooth BLE · NanoHTTPD |
| Persistence | Room · ObjectBox · DataStore |
| Image       | Glide · Coil |
| Reactive    | Coroutines · Flow · RxJava 3 · LiveData |
| Messaging   | EventBus · RxEventBus · LiveEventBus · FlowEventBus |
| ML / AI     | LiteRT（原 TensorFlow Lite）· CompiledModel / Interpreter · Accelerator（CPU / GPU / NPU） |
| Others      | WorkManager · Paging 3 · SplashScreen · MMKV |
| Performance | Jetpack Macrobenchmark · Baseline Profile · Compose Compiler Stability · DiffUtil · LruCache |
| Quality     | Spotless · ktlint · Dependency Guard · Android Lint |
| CI/CD       | GitHub Actions（格式检查 / Lint / 单测 / 依赖守卫 / 打包 并行矩阵） |

> 各库版本详见 `gradle/libs.versions.toml`。

---

## Application 初始化（两种方案可手动切换）

工程演示两种 Application 级别的初始化方案，二者通过 `AndroidManifest` 中的
`android:name` 切换（`App` ↔ `AppHilt`），同一时刻只有一种生效：

| 方案 | 机制 | 入口 | 各模块接入方式 |
|------|------|------|----------------|
| 手动方案 | 继承 `BaseAppInit`，在 `App.initApp()` 中 `registerAppInit(...)` | `app.App` | 模块提供 `XxxApp : BaseAppInit` |
| Hilt 方案 | 实现 `IAppInit`，用 `@XxxInit` 限定符经 `@Binds` 绑定，注入 `AppHilt` 调用 | `app.AppHilt`（`@HiltAndroidApp`） | 模块提供 `XxxInitImpl : IAppInit` + `XxxModule` |

已接入两套方案的模块（`@XxxInit` 与 `registerAppInit` 一一对应）：

- `module_event`：`EventApp`（手动）/ `EventInitImpl` + `EventModule`（Hilt）
- `module_widget_thirdparty`：`WidgetThirdpartyApp` / `WidgetThirdpartyInitImpl` + `WidgetThirdpartyModule`
- `module_flutter`：`FlutterApp` / `FlutterInitImpl` + `FlutterModule`
- `module_arch`：`ArchApp` / `ArchInitImpl` + `ArchModule`

> 手动方案在 `App.initApp()` 中注册 `EventApp / ArchApp / WidgetThirdpartyApp / FlutterApp`；
> Hilt 方案在 `AppHilt.onCreate()` 中按 `baseInit → appInit → eventInit → archInit → widgetThirdpartyInit → flutterInit` 顺序调用。

---

## Project Structure

```
MyApplication/
├── app                         # 壳工程（Hilt + ARouter 入口）
├── build-logic                 # Convention Plugin，统一插件配置
├── gradle/libs.versions.toml   # 统一版本目录
├── docs                        # 文档（modules / libs / di / event / network / transfer / bluetooth / build-logic / conventions / modularization / engineering）
├── basic                       # 基础设施层
│   ├── basic_lib               # BaseActivity / Fragment / ViewModel / 通用工具
│   ├── basic_shared            # 通用 Bus、Router、内联日志 UI 脚手架与 JSON 格式化
│   ├── basic_model             # 纯领域模型层（JVM 库，零 Android 依赖，版本游标与共享数据实体）
│   ├── basic_datastore         # 键值与偏好存储（Proto DataStore、版本游标持久化与 Flow 响应式流）
│   ├── basic_database          # 本地持久化数据库层（Room 实体、DAO、Database 实例与本地数据源）
│   ├── basic_network           # 远程网络通信层（Retrofit API、网络 DTO、远程数据源）
│   ├── basic_repo              # 数据仓库层（纯数据仓库聚合门面、SSOT、Repository 基类与装配）
│   ├── basic_sync              # 离线增量同步调度层（WorkManager + Synchronizer；ServiceLocator / Hilt Worker 平行装配）
│   ├── basic_server            # 服务端基础模块
├── flutter                     # Flutter 层（add-to-app 集成）
│   ├── flutter_demo            # Flutter Demo Catalog 子工程（15 个顶层分组 / 150 个叶子示例页，GoRouter + AutoRoute 双路由）
│   └── flutter_libs            # Flutter 本地库（lib_network_dio / lib_network_http 独立网络封装、lib_image_loader 内核可切换、lib_event_bus 事件总线、lib_storage 键值存储、lib_bluetooth 蓝牙、lib_mqtt MQTT、lib_websocket WebSocket）
├── libs                        # 可复用的业务能力库
│   ├── lib_okhttp              # OkHttp 封装（DSL、多实例及缓存生命周期、安全日志、OkHttp 控制 Header、上传下载进度）
│   ├── lib_retrofit            # Retrofit 封装（DSL、Gson 响应转换、可空 Parcelable 响应、加载状态 View）
│   ├── lib_retrofit_rx         # RxJava3 + Retrofit（注解接口、默认调度与 Rx 回调）
│   ├── lib_rx_request          # 分层的 RxRequest 动态 Retrofit 请求 Builder
│   ├── lib_ktor                # Ktor 项目级封装（固定 OkHttp Engine、Plugin 配置、可空 Parcelable 响应与常用请求）
│   ├── lib_volley              # Volley 封装（轻量级 HTTP）
│   ├── lib_websocket_okhttp    # OkHttp WebSocket 封装
│   ├── lib_websocket_java      # Java-WebSocket 封装
│   ├── lib_rx_download         # Retrofit + Rx 下载（统一回调、条件续传、物理终止并发屏障与聚合进度）
│   ├── lib_rx_upload           # Retrofit + Rx 链式 POST Multipart 上传（单/多文件、UploadResult 与进度）
│   ├── lib_netty               # Netty TCP 封装
│   ├── lib_mqtt                # MQTT 各客户端复用回调接口（MqttClientListener）
│   ├── lib_mqtt_hivemq         # MQTT 客户端封装（HiveMQ 异步 API，复用 lib_mqtt 回调接口）
│   ├── lib_mqtt_paho_service   # MQTT 客户端封装（Paho Android Service fork，MqttAndroidClient）
│   ├── lib_nanohttpd           # NanoHTTPD 服务器封装
│   ├── lib_eventbus            # EventBus 事件总线封装
│   ├── lib_image_loader        # Glide / Coil 图片加载封装（IImageLoader 接口 + 内核可切换）
│   ├── lib_ninepatch           # NinePatch 图片处理工具
│   └── lib_widget              # 自定义 Widget 控件集合
└── modules                     # Feature 模块（按技术领域分组）
    │
    ├── [UI 交互]
    │   ├── module_widget       # 标准控件（Dialog / PopupWindow / FlexBox / RecyclerView / ViewPager / ViewFlipper / WebView）
    │   ├── module_tab          # Tab 导航（FragmentTabHost / RadioGroup / ViewPager / ViewPager2 / FlycoTabLayout 联动）
    │   ├── module_anim         # 动画（原生属性/过渡动画 + 第三方动画库 Lottie / Rive / SVGA / PAG / VAP）
    │   ├── module_widget_custom  # 自定义控件（AlertDialog / CustomPopWindow / BlurView / NinePatch / 跑马灯 / 验证码）
    │   ├── module_widget_thirdparty   # 第三方 UI 库（Banner / CountdownView / PhotoView / ShadowLayout / SwipeLayout / RealtimeBlurView / CityPicker / PickerView / PictureSelector / LoadSir）
    │   ├── module_chart        # 数据可视化（MPAndroidChart：折线图 / 柱状图 / 饼图 / 雷达图 / 多图表联动看板）
    │   └── module_markdown     # Markdown 渲染与 AI 流式交互（Markwon 渲染 / Prism4j 代码高亮 / 流式打字机 / AI 聊天）
    │
    ├── [多媒体]
    │   ├── module_image_loader # 图片加载（Coil / Glide / lib_image_loader）
    │   ├── module_media        # 相机采集（CameraX 拍照 / 录像）
    │   ├── module_graphics     # 原生图像渲染与特效（RenderEffect 模糊与 HardwareRenderer 离屏渲染 / RenderScript 历史计算）
    │   └── module_gpuimage     # GPU 图像滤镜处理（GPUImage：滤镜实时预览 / 参数调节 / FilterGroup 滤镜链 / 相机实时帧滤镜 / 滤镜拍录）
    │
    ├── [网络通信]
    │   ├── module_http         # HTTP 网络请求（HttpURLConnection / Volley / OkHttp / Retrofit / Rx 动态请求与文件传输 / Ktor）
    │   ├── module_sse          # SSE 流式推送（OkHttp / Ktor 两条线，DeepSeek 大模型流式对话）
    │   ├── module_socket       # Socket 长连接（WebSocket：OkHttp / Java-WebSocket；TCP：Netty）
    │   ├── module_mqtt         # MQTT 发布 / 订阅专项示例
    │   └── module_bluetooth    # 蓝牙通信（BLE 客户端：原生 SDK / Nordic / FastBle / RxAndroidBle 四套方案）
    │
    ├── [数据存储]
    │   ├── module_database     # 数据库（Room / ObjectBox）
    │   └── module_storage      # 键值存储（DataStore / MMKV）
    │
    ├── [系统能力]
    │   ├── module_async        # 异步处理（AsyncTask / HandlerThread）
    │   ├── module_scheduler    # 后台任务调度（JobScheduler / WorkManager / Sync Worker 装配平行对）
    │   ├── module_component    # 组件交互（Broadcast / Service / ActivityResult / OnBackPressed）
    │   ├── module_system_service  # 系统服务与底层能力（Notification / Permission / FloatWindow / TimeZoneMonitor）
    │   ├── module_security     # 安全（Android Keystore 硬件级安全密钥与 ECDSA 签名）
    │   └── module_ipc          # 跨进程通信（AIDL / Messenger）
    │
    ├── [AI 与机器学习]
    │   └── module_ml           # 机器学习（LiteRT 2.x 端侧推理：手写识别 / 图像分类 / 语义分割 / 文本情感分类 / 零样本分类 / 三套语音合成 + CPU/GPU 硬件加速）
    │
    ├── [架构与工程]
    │   ├── module_arch         # 架构模式（MVP / MVVM / MVI / Compose MVI 并列分包）
    │   ├── module_di           # 依赖注入（Hilt / Koin）
    │   ├── module_event        # 事件总线（EventBus / RxEventBus / LiveEventBus / FlowEventBus）
    │   ├── module_reactive     # 响应式编程（Flow / RxJava 操作符对照）
    │   └── module_performance  # 性能优化（ContentProvider / App Startup / 启动门控与双轨耗时统计 / Baseline Profiles / JankStats+Tracing / IdleHandler / AsyncLayoutInflater / LruCache / DiffUtil / RecycledViewPool / ConcatAdapter）
    │
    ├── [Kotlin & Jetpack]
    │   ├── module_kotlin       # Kotlin 语言特性（Coroutines / Flow）
    │   └── module_jetpack      # Jetpack 基础架构（Lifecycle / Paging / ViewModel）
    │
    ├── [Compose & Flutter]
    │   ├── module_compose      # Compose 示例（Navigation / 手势 / 拖拽 / SmartRefresh）
    │   └── module_flutter      # Flutter 子工程
    │
    └── [Sample & Feature]
        ├── module_sample       # 技术示例（Hook / Typeface）
        └── module_feature      # 业务功能（转盘 / 麦位动画 / 图片裁剪 / 弱网处理）
```

---

## Modules Detail

### module_widget（标准控件）

演示 Android 标准 UI 组件。

- AppBar / Dialog / PopupWindow / FlexBox
- RecyclerView（基础 / 嵌套滚动）
- ViewPager / ViewPager2
- ViewFlipper / WebView

### module_widget_custom（自定义控件）

演示项目自定义实现的 UI 控件。

- 高斯模糊（BlurView）
- 裸眼 3D 效果（Sensor3D）
- 跑马灯（MarqueeView）
- 无限滚动 ImageView
- 验证码控件
- BottomSheetDialog / AlertDialog
- PopupWindow 封装（CustomPopWindow）
- Spinner / TitleBar
- 九宫格拉伸图片（NinePatch）

### module_widget_thirdparty（UI 库）

第三方 UI 控件库集中展示，聚焦可复用的 View/ViewGroup 控件、复合 UI 选择器与第三方页面多状态管理。

- 轮播：Banner
- 倒计时：CountdownView
- 图片缩放：PhotoView
- 阴影：ShadowLayout
- 侧滑：SwipeLayout
- 模糊：RealtimeBlurView
- 选择器 / 多媒体：CityPicker（城市选择器）/ PickerView（滚动选择器）/ PictureSelector（图片选择器）
- 多状态管理：LoadSir（Activity / Fragment 多状态管理、Loading / Error / Success 切换与点击重试）

### module_chart（数据可视化）

第三方图表库 MPAndroidChart 专项演示，覆盖基础图表与多图表联动看板。

- **LineChart**：双曲线收支对比、Cubic 贝塞尔平滑曲线、渐变面积填充与自定义 MarkerView 悬浮 Tooltip
- **BarChart**：季度目标 vs 实际销售额分组柱状图、柱顶圆角与达成率联动分析
- **PieChart**：成本预算环形甜甜圈图、中心总额标注与扇区点击外扩动画
- **RadarChart**：六维技术能力评估模型、双数据集半透明覆盖对比
- **ChartLinkage**：时间轴折线图主控，联动部门成本柱状图与渠道获客饼图实时重绘

> 同主题的 Compose Canvas 自绘图表见 `module_compose`（LineChart / BarChart / PieChart / RadarChart / ChartLinkage）。

### module_tab（Tab 导航）

演示 Fragment + Tab 导航的多种实现方式。

- FragmentTabHost + TabWidget
- RadioGroup + FrameLayout Tab
- ViewPager + RadioGroup 联动
- BottomNavigation + Fragment（底部导航栏）
- FlycoTabLayout（Sliding / Common / Segment 三种样式）

### module_anim（动画）

演示 Android 原生动画机制与第三方动画库。

- ObjectAnimator 属性动画（透明度/旋转/缩放/平移）
- AnimatorSet 动画组合（顺序/同时/Builder 编排）
- ValueAnimator 差值动画 + 插值器对比 + ViewPropertyAnimator
- 视图过渡动画（ChangeBounds / Fade / Slide / AutoTransition）
- Activity 过渡动画（分解 / 滑动 / 淡入 / 共享元素）
- Lottie 动画播放器（Airbnb Lottie）
- SVGA 动画播放器（YY SVGA）
- SVGA 动态图片插入（SVGADynamicEntity 按 imageKey 换图）
- PAG 能力五则（腾讯 libpag：播放 / 替换图像 / 替换文字 / 图层属性 / 渲染树组合；播放页纯预览，另四页操作项直连 `replaceImage` / `replaceText` / `setMatrix` / `addLayer` 等库 API。后两则是 PAG 独有能力：图层属性定义在 `PAGLayer` 基类、与槽位无关；渲染树组合依赖 `PAGFile extends PAGComposition`，可把多个素材拼成一棵渲染树，SVGA 无对应 API）
- VAP Alpha 视频动画（腾讯开源版：AnimView 硬解播放 + IFetchResource 按 srcTag 融合图文 + 循环/缩放模式切换）
- Rive 矢量动画与状态机（官方 View 轨道 RiveAnimationView：skills.riv 装载播放 + "Designer's Test" 状态机 Level 数字输入切换）

### module_markdown（Markdown 渲染与 AI 流式交互）

原生高性能 Markdown 渲染、Prism4j 多语言代码高亮、打字机流控与大模型 AI 聊天流式交互。

- **Markwon 基础与扩展渲染**：基于 AST 解析的高性能原生 Spannable 渲染、GFM 表格、任务清单、HTML 标签、Glide 图片与自定义主题样式
- **Prism4j 多语言代码高亮**：Kotlin / Java / Python / JS / SQL / Shell / C++ 多语言词法分析语法着色、Darkula 暗黑与 Light 明亮主题定制、协程后台异步染色优化
- **流式打字机与语法容错**：`TypewriterEngine` 动态自适应时钟流控（积压自适应调速 + 标点呼吸停顿 + 暂停/跳过）、`MarkdownStreamFixer` 未闭合代码块与行内标签虚拟自动补全、呼吸闪烁光标
- **AI 流式对话完整实战**：`RecyclerView Payload` 局部细粒度增量刷新（0 掉帧、0 重绘闪烁）、智能吸底滚动与手势打断识别、悬浮“回到最新内容”按钮、多轮对话管理、一键复制代码与多场景大模型推流联调

### module_image_loader（图片加载）

图片加载专项模块，集中展示 Coil、Glide 以及项目级 `lib_image_loader` 统一封装。

- Coil：Coil 3 原生加载（基础 / crossfade / placeholder / error）
- Glide：Glide 4 原生加载（circleCrop / RoundedCorners / centerCrop / crossFade）
- ImageLoader：`lib_image_loader` 统一封装（IImageLoader 接口 + Coil / Glide 内核无感切换）

### module_gpuimage（GPU 图像滤镜处理）

演示基于 OpenGL ES 的 GPU 图像滤镜库 GPUImage（GPUImageView + GPUImageFilter 子类，与 iOS GPUImage 同源 shader）。

- **滤镜实时预览**：GPUImageView 载入图片后 `setFilter()` 无缝切换 16 种内置滤镜（怀旧 / 黑白 / 素描 / 卡通 / 边缘检测 / 像素画等），`capture()` 后台取帧并保存系统相册
- **滤镜参数实时调节**：复用滤镜实例连续调用参数 setter（亮度 / 对比度 / 饱和度 / 伽马 / 曝光 / 色相 / 锐度 / 像素化 / 色调分离）
- **滤镜链组合**：GPUImageFilterGroup 多级滤镜串联渲染（FBO 离屏过渡），模拟后期工作流
- **相机实时帧滤镜**：CameraX `ImageAnalysis` 连续取帧，经 `GPUImageRenderer#onPreviewFrame` 上传纹理后由滤镜逐帧渲染（图像源由静态图扩展为相机帧流）

### module_media（多媒体）

演示 Android 多媒体能力，按用例（UseCase）拆分为独立示例页。

- **拍照**：ImageCapture 用例（预览取景 + 单张照片捕获 + 结果预览）
- **录像**：VideoCapture 用例（多级分辨率回退 + 音频可选 + 录像回放）

### module_graphics（原生图像渲染与特效）

演示 Android 原生底层图形图像处理、着色器与渲染特效。

- RenderEffect 渲染效果（Android 12+，View 模糊与 HardwareRenderer 离屏渲染）
- RenderScript 图像处理（已废弃，历史参考）

### module_http（HTTP 网络请求）

集中演示基础 HTTP 客户端（HttpURLConnection、Volley）、OkHttp、Retrofit（Call / 协程 / RxJava）以及 Rx 动态请求与文件传输。请求页统一使用 `BasicResponseActivity` 居中展示初始说明，并在运行后内联追加响应、日志与原位更新进度；各网络封装的职责、生命周期与差异详见 [Android 网络请求封装](docs/04-domains/network.md)，上传、下载与并发约定详见 [文件上传与下载](docs/04-domains/transfer.md)。

- `httpurl`：HttpURLConnection 原生网络请求
- `volley`：Volley 基础请求
- `okhttp`：`lib_okhttp` DSL 与 OkHttp 原生请求
- `retrofit`：Retrofit 原生 `Call` 与 `lib_retrofit` DSL
- `retrofit_coroutine`：Retrofit 协程挂起函数原生调用与 `lib_retrofit` DSL
- `retrofit_rx`：RxJava 原生订阅与默认网络策略
- `request`：`RxRequestActivity` 基于 `BasicResponseActivity` 展示 `lib_rx_request` Form、JSON 与 Multipart 动态请求
- `download`：`RxDownloadActivity` 复用页面级 Rx Retrofit 和统一 `RxDownloadCallback`，展示条件断点续传与单/多文件并发下载
- `upload`：`RxUploadActivity` 复用页面级 Rx Retrofit 和统一 `RxUploadCallback`，展示单/多文件 POST Multipart 上传

### module_sse（SSE 流式推送）

演示 Server-Sent Events (SSE) 协议在现代 AI 大模型（DeepSeek 官方 API）对话场景下的流式落地，覆盖 OkHttp 与 Ktor 两条客户端线。

- **OkHttp SSE**：原始回调、RxJava Observable 封装与 Coroutines Flow 协程生命周期感知三种版本
- **Ktor SSE**：Ktor Client + SSE Plugin 的原始回调与 Coroutines Flow 封装版本
- 两条线均以 DeepSeek POST Prompt 为链路：逐 Token 流式输出，收到 `[DONE]` 结束

### module_socket（WebSocket & TCP Socket）

WebSocket 与 Netty TCP Socket 专项功能演示。

- **OkHttp WebSocket**：OkHttp 原生连接与 RxJava 封装
- **Java-WebSocket**：Java-WebSocket 客户端、RxJava 封装与内置本地服务端（Port 5566）
- **Netty TCP Socket**：Netty TCP 客户端、RxJava 封装与内置本地服务端（Port 5567）

### module_mqtt（MQTT 发布 / 订阅）

MQTT 消息队列遥测传输专项演示，使用 EMQX 公共 Broker，提供两种客户端实现对比。

- **HiveMQ MQTT Client**：`lib_mqtt_hivemq` 封装，异步 API（流式 Builder + CompletableFuture 回调），依赖 Netty
- **Eclipse Paho Android Service**：`lib_mqtt_paho_service` 封装，MqttAndroidClient 绑定 MqttService（BroadcastReceiver + Service 通信）；采用 hannesa2 维护 fork（官方 1.1.1 已停更，在 targetSdk 34+ 上会因 Receiver 注册缺少导出标志崩溃）

两者均覆盖：连接、订阅、发布（QoS 0/1/2）与断开。

### module_bluetooth（蓝牙通信）

低功耗蓝牙（Bluetooth Low Energy, BLE）客户端开发，四套方案并列对比。

- **原生 SDK**：扫描（动态权限 / 扫描模式 / RSSI 与广播数据解析）、连接与 GATT 交互（服务发现 / MTU 协商 / 读写特征与 Notify）、协程队列与分包传输
- **Nordic 官方库**：BleManager 工业级架构、扫描与设备发现、挂起式连接与读写、`.split()` / `.merge()` 大数据流式分包拼包
- **FastBle**：链式扫描与规则过滤（BleScanRuleConfig）、链式连接与 UUID 驱动读写回调
- **RxAndroidBle**：Observable 响应式扫描与过滤、`establishConnection` 管道连接与 RxJava 流控

### module_database（数据库）

结构化与对象型数据库方案。

- **Room**：Jetpack 官方数据库持久化框架，演示 CRUD、Flow 响应式数据流、RxJava Single 异步查询及批量事务操作
- **ObjectBox**：高性能 NoSQL/对象数据库，演示实体存储、Box CRUD 与对象查询

### module_storage（存储）

轻量级键值数据持久化方案。

- **DataStore**：Jetpack 现代化键值存储（Preferences / Proto 两种存储）
- **MMKV**：腾讯开源高性能键值存储，基于 mmap 内存映射

### module_async（异步处理）

演示 Android 线程/协程层面的异步机制。

- AsyncTask 异步任务
- HandlerThread 线程间通信

### module_component（组件交互）

演示 Android 四大组件间的交互机制。

- BroadcastReceiver 广播注册与发送
- ActivityResultContracts 新版结果回调 API
- OnBackPressedDispatcher 返回键拦截
- Service 绑定（bindService）与前台服务

### module_system_service（系统服务）

演示 Android 系统级服务。

- NotificationChannel 通知渠道创建与通知发送
- 运行时权限批量申请（Jetpack 契约与 PermissionX 链式开源库两套方案）
- 系统级悬浮窗：WindowManager + TYPE_APPLICATION_OVERLAY、拖拽与边缘自动吸附、SYSTEM_ALERT_WINDOW 授权
- 悬浮窗框架：EasyFloat（应用内悬浮窗，免权限；库亦支持全局悬浮窗）
- TimeZoneMonitor 系统时区监视器（ACTION_TIMEZONE_CHANGED 广播 + Flow 推流；与 NetworkMonitor 同属 Environment Monitors）

### module_security（安全）

演示 Android 系统安全边界内的密钥管理与签名能力（Android Keystore 硬件级密钥，私钥不出系统安全边界）。

- 安全密钥创建：EC P-256 密钥对生成与复用检测
- 密钥信息读取：安全级别与信任等级解析（StrongBox / TEE / 软件）
- ECDSA challenge 签名：challenge-response 防重放签名场景
- 密钥删除：测试重置、设备解绑与账号切换场景

### module_scheduler（后台任务调度）

演示 Android 后台任务调度，聚焦「任务调度」主题。

- JobScheduler 定时任务调度
- WorkManager 现代化可靠后台任务调度与加急前台服务
- Sync Worker 装配平行对：`ServiceLocatorSyncWorker`（ServiceLocator 查单例）与 `HiltSyncWorker`（`@HiltWorker` 构造注入）

### module_ipc（跨进程通信）

演示 Android 跨进程通信（IPC）的两种基于 Binder 的方案。

- AIDL 跨进程通信（绑定 / 解绑 / 远程调用）
- Messenger 跨进程通信（IPC）

### module_ml（机器学习）

演示 Google 官方轻量级端侧推理框架 LiteRT（原 TensorFlow Lite）的核心技术链路、多模态模型实战、硬件加速与落地实践。推理 API 以 **LiteRT 2.x 的 `CompiledModel`** 为主（流式语音合成的两张 variable-tensor 图与官方一样走 `Interpreter`），覆盖官方 `samples/litert/` 中 **9 个有 Android 实现的示例的全部**（视觉 3 / 文本 2 / 语音 4），实现与预处理均与官方 sample 对齐。

- **视觉模型实战**：MNIST 手写数字识别（画板整图拉伸 28×28，模型输出末尾即 Softmax）、EfficientNet-Lite 图像分类（**1000 类输出，无背景类**，与内嵌标签表直接下标对齐）、Selfie Multiclass 人像语义分割（6 类逐像素 argmax）
- **文本模型实战**：文本情感分类（词表取自模型内嵌 metadata，两套格式分别解析；支持平均词向量与 MobileBERT 两套输入签名，INT32 定长输入张量）、Laya 多语言零样本分类（提示词构建 + 主图/动作头双图 + 校准解码）
- **语音模型实战**：Matcha-TTS 英文语音合成（神经 G2P + 扩散解码器 + 声码器）、KittenTTS 流式语音合成（动态序列长度 + 逐句生产者/消费者边合成边播放）、Qwen3-TTS 语音语言模型合成（talker + MTP + codec **三图宿主循环**，KV cache ping-pong）、语音识别（**6 个 ASR 模型**，文件 / 麦克风双输入，重叠窗口 + 编辑距离对齐，未确认文本标灰）
- **图像预处理与内存规范**：整图拉伸重采样（与官方 `createScaledBitmap` 一致）、`RAW_0_255` / `[-1,1]` / `[0,1]` 三类归一化、`TensorBuffer` 读写与 Top-K / argmax 后处理（模型输出已是概率，**不叠加 Softmax**）
- **硬件加速**：`Accelerator` 在引擎编译期选定后端（CPU 多线程 / XNNPACK / GPU / NPU），切换即重建引擎；GPU 后端失败时如实回退 CPU 并注明原因
- **模型资产双轨**：5 个轻量模型内嵌 assets（约 62 MB），其余 5 个任务的模型（44 MB ~ 1.67 GB）**首次使用时运行时下载**，带断点续传与「已下载不重下」——与官方这几个 sample 的做法一致
- **质量保障**：`TFLiteModelHelper` 的纯函数、生命周期闸门、语音合成解析逻辑与 ASR 的宿主侧算法（log-Mel 对真 librosa、分词器对真 HF `tokenizers`）由 **140 个 JVM 单元测试**覆盖（含变异法验证）
- **底层内存规范**：assets / 私有目录两种引擎构建路径、引擎串行队列下的 Native 资源生命周期管理、端侧大模型 SLM 落地架构

### module_arch（架构模式）

架构模式对比 Demo，覆盖 Android 开发中主流的架构方案。各架构在模块内按 `mvp`、`mvvm`、`mvi`、`compose` 分包并列管理。

| 模式 | 说明 |
|------|------|
| MVP | Presenter 持有 View 引用，手动桥接 |
| MVVM | LiveData + ViewModel，UseCase 封装单一业务逻辑 |
| MVI | 单向数据流：State → UI → Intent → ViewModel → State |
| Compose MVI | Jetpack Compose + MVI 单向数据流 + SmartRefresh 下拉刷新与分页 |

### module_di（依赖注入）

主流依赖注入方案对比与实战。

- **Hilt**：基于 Dagger 2 的编译期依赖注入，覆盖构造注入、接口绑定（@Binds）、第三方对象构建（@Provides）、限定符（@Qualifier）、上下文限定符（@ApplicationContext / @ActivityContext）、作用域生命周期（@Singleton / @ActivityScoped）、@HiltViewModel 及非组件入口点（@EntryPoint）
- **Koin**：基于 Kotlin DSL 的实用主义运行时依赖注入，覆盖 singleOf / factoryOf 声明、接口绑定（bind）、具名限定符（named）、动态参数注入（parametersOf）、Koin ViewModel（viewModelOf / by viewModel）及 Scope 作用域管理

### module_event（事件总线）

从各架构/框架中抽离出的**消息总线专项模块**，统一展示四种 EventBus 实现的差异。

| Bus          | Delayed | Ordered | Sticky | Lifecycle | Cross-process | Thread dispatch |
|--------------|---------|---------|--------|-----------|---------------|-----------------|
| EventBus     | ❌      | ✅      | ✅     | ❌        | ❌            | ✅              |
| RxEventBus   | ❌      | ✅      | ✅     | ❌        | ❌            | ✅              |
| LiveEventBus | ✅      | ✅      | ✅     | ✅        | ✅            | ❌              |
| FlowEventBus | ✅      | ✅      | ✅     | ✅        | ❌            | ✅              |

### module_reactive（响应式编程）

Kotlin Flow 与 RxJava 操作符对照演示，两组页面分组一一对应，便于对比学习。

- **Flow 操作符**：flowOf/asFlow 创建、map/flatMapConcat/buffer 变换、filter/take/distinct 过滤、zip/combine 组合、catch 错误降级
- **RxJava 3 操作符**：just/range 创建、map/flatMap/buffer 变换、filter/take/distinct 过滤、zip/concat 组合、onErrorReturn 错误恢复

### module_performance（性能优化）

演示 Android 启动与初始化、布局解析与列表渲染等多维度的性能优化与深度调度机制。

- **ContentProvider**：启动早期无侵入自动初始化时序机制与冷启动多 Provider 耗时分析
- **App Startup**：Jetpack 应用初始化组件（单个 InitializationProvider 聚合托管与 DAG 依赖拓扑排序）
- **Baseline Profiles**：Jetpack 基线配置文件（ART 运行时 AOT 预编译提速与 ProfileInstaller 诊断）
- **IdleHandler**：主线程空闲调度（单次/持续监听与延迟初始化）
- **AsyncLayoutInflater**：异步布局解析与 ViewPreloadManager 视图预加载池（0ms 秒开）
- **LruCache**：内存缓存设计模式（Cache-Aside 回源与容量淘汰）
- **ConcatAdapter**：模块化列表组合与 ViewType 隔离刷新
- **RecycledViewPool**：RecyclerView 跨列表/Tab 共享视图池复用
- **DiffUtil**：列表差量计算与 Payload 细粒度局部刷新
- **JankStats + Tracing**：JankStats 运行时卡顿采集、PerformanceMetricsState UI 状态归因、自定义 trace section，可在 System Trace / Perfetto 中对齐查看
- **AnchorTask**：多线程并发 DAG 任务编排、入度依赖流转与 CountDownLatch 锚点卡点等待
- **启动门控（StartupGate）**：首屏 Layout-Ready（doOnNextLayout + post + STARTED）与 5s 超时竞速门控、allowTimeout 分级放行，以及基于 CompletableDeferred 的异步服务就绪门闩（路由 `/Performance/StartupGate`）
- **启动耗时统计（StartupMetrics）**：手动轨 `App` 与 Hilt 轨 `AppHilt` 100% 对等接入 `basic_lib` 的 `StartupOrchestrator` 与 `StartupMetricsStore`（StateFlow SSOT），实时展示模块细分耗时、Layout-Ready 与 `reportFullyDrawn` 偏移，并配合 `:benchmarks` 做门控开/关 Macrobenchmark 对照（路由 `/Performance/StartupMetrics`）

### module_kotlin（Kotlin 语言特性）

Kotlin 语言特性在 Android 上的实践。

- **Coroutines 协程**：结构化并发、线程切换调度（Dispatchers）、async/await 并行提速、supervisorScope 异常隔离、withTimeoutOrNull 超时协作式取消与 CoroutineExceptionHandler
- **Flow 数据流**：冷流收集（repeatOnLifecycle）、变换操作符（map/filter/take）、zip/combine 双流组合、debounce + flatMapLatest 搜索防抖、StateFlow vs SharedFlow 热流机制、catch 异常捕获与 retry 自动重试
- **Channel 通道与回调桥接**：Channel 4 种缓冲模式（RENDEZVOUS/BUFFERED/CONFLATED/UNLIMITED）、produce 生产消费模型、callbackFlow 传统监听器桥接（awaitClose 优雅反注册防泄漏）与 channelFlow 跨协程并发发射
- **Concurrency 并发与同步**：Mutex 非阻塞互斥挂起锁（杜绝线程阻塞与死锁）、Semaphore 信号量最大并发度限流、select 多路复用异步竞速与 withContext(NonCancellable) 关键清理保障
- **Delegate 委托机制**：类委托（by base）、自定义 ReadWriteProperty、by lazy 延迟初始化、observable 变更监听、vetoable 条件拦截、Map 映射委托、属性别名重定向与 notNull 非空校验
- **Inline 内联函数**：作用域函数对比（with/let/run/also/apply）、reified 泛型实化与 JSON 解析、自定义内联高阶扩展、noinline 与 crossinline 修饰符
- **Syntax 现代语法与 DSL**：操作符重载（+/*/[ ]/in/invoke）、中缀函数（infix fun）、解构声明（Data Class 与 componentN）、密封接口（Sealed Interface）when 编译器穷举与 @DslMarker 类型安全 DSL 构建器

### module_jetpack（Jetpack 组件库）

Jetpack 通用基础架构与生命周期数据流组件。

- **Lifecycle**：生命周期感知（DefaultLifecycleObserver、ProcessLifecycleOwner 全局前后台、repeatOnLifecycle / flowWithLifecycle 安全数据流收集）
- **Paging 3**：分页加载（含 RemoteMediator + RemoteKey 方案）
- **ViewModel**：ViewModel / ViewModelProvider.Factory 多种创建方式（标准 Factory、DSL viewModelFactory、SavedStateHandle 与 Fragment 作用域共享）

### module_compose（Compose 示例）

Jetpack Compose 示例，覆盖声明式 UI 核心能力。

- 基础组件：Text / Image / Button / Canvas / ConstraintLayout / CompositionLocal / LazyColumn
- Navigation：NavHost / NavigationBar（Material 3 底部导航栏）
- 手势：Draggable / DragGestureDetector / AnchoredDraggable / GuaguaCard
- 状态：remember / rememberSaveable / SmartRefresh（下拉刷新）
- 布局：ScrollableTab / HorizontalPager / CoordinatorLayout
- 其他：BackHandler

### module_flutter（Flutter 子工程）

Flutter 双栈落地的宿主模块：以 add-to-app 方式嵌入 `flutter/flutter_demo` 子工程，入口 `FlutterMainActivity`（`/Flutter/Main`）。子工程本身是一个独立的 Demo Catalog——首页 → 目录页 → 示例页三层，**15 个顶层分组 / 150 个叶子示例页**，`catalog.dart` 描述目录树、`GoRouter` 与 `AutoRoute` 双路由并存（`AppRouterType` 常量切换）。完整清单见 [flutter_demo README](flutter/flutter_demo/README.md) 与 [demos.md](flutter/flutter_demo/docs/demos.md)。

| 分组 | 内容 | Android 对照 |
|------|------|--------------|
| basics / layout | 完整小型应用；14 个子目录的布局与交互（容器 / 线性 / 层叠 / 流式 / Sliver / 滚动 / 弹窗 / 手势 / 过渡 / 自适应 / 异步 / 异步组件 / 装饰 / 状态原语） | module_widget、module_tab |
| state_management | Provider / Cubit / Bloc / Riverpod | module_arch |
| network | Dio / package:http / WebSocket / MQTT | module_http、module_socket、module_mqtt |
| bluetooth | 扫描与权限、GATT 服务发现与读写、Notify 监听、MTU 协商与分包拼包 | module_bluetooth |
| storage | shared_preferences / secure_storage / Hive / Drift / Sqflite / Isar / ObjectBox / 路径工具 | module_storage、module_database |
| image | cached_network_image / ExtendedImage / 压缩 / 裁剪 / 选择 / PhotoView / 微信风格选择器 | module_image_loader |
| animation | Lottie / PAG / Rive / SVGA / SVG / VAP | module_anim |
| video | video_player / Chewie | module_media |
| ml | 9 个 LiteRT 示例（视觉 3 / 文本 2 / 语音 4） | module_ml |
| chart | fl_chart 折线 / 柱状 / 饼图 / 雷达图 / 多图表联动看板 | module_chart |
| markdown | 渲染 / 多语言代码高亮 / 流式打字机 / AI 流式对话 | module_markdown |
| engine | CustomPainter 粒子系统、贝塞尔签名板、自定义 RenderObject 环形布局、交错动画、GLSL 片段着色器、沿路径动画、3D 翻转卡片、自定义手势识别 | 无对应（Flutter 引擎层专有） |
| packages | 通知 / 权限 / WebView / URL 启动 / 屏幕适配 / 下拉刷新 / 字体 / 链接识别等三方包 | module_widget_thirdparty |
| showcase | 杂项展示（本地字体等） | module_sample |

- **网络请求**：`lib_network_dio`（DioClient）与 `lib_network_http`（HttpClient）两个独立本地 package，与 Retrofit 共享 `code/message/data` 业务响应和 `code/message/cause` 异常契约，并统一常用 HTTP 方法、请求体与请求取消；日志沿用各自实现且不做脱敏
- **图片加载**：`lib_image_loader` 本地 package（`IImageLoader` 接口 + `ImageLoader` 门面），默认内核 cached_network_image，切换内核调用方零改动，与 Android `lib_image_loader` 结构对齐
- **ML 双端对照**：与 `module_ml` 是两套独立演进的实现——本侧走 `tflite_flutter` 经典 `Interpreter` + 多签名图 FFI（原生库由 `tools/android/apply_android_tflite_flutter.dart` 补丁升到 LiteRT 2.3.0），Android 侧走 2.x `CompiledModel`；示例清单一一对应
- **构建开关**：`-PenableFlutter=false` 时本模块切到 `src/noFlutter` 源集、不依赖 `:flutter` 子工程（无 Flutter SDK 的环境与 CI 使用）

### module_sample（技术示例）

技术技巧与底层探索。收纳不依赖特定业务场景的单点技术技巧、底层 API 机制探索与实验性代码，保持轻量独立，不污染通用架构模块。

- **View Hook**：反射技术（动态代理替换 OnClickListener）
- **自定义字体**：字体加载（Typeface.createFromAsset）

### module_feature（业务功能）

实战业务场景脱敏。收纳从公司真实商业项目中抽离、脱敏出的典型复合业务场景，展示端到端的真实业务落地能力（UI + 业务逻辑 + 状态联动），不追求强行抽象为纯通用控件。

- 转盘抽奖（旋转动画）
- 麦位动画（自定义 LayoutManager）
- 图片裁剪（Intent 调用系统裁剪，图库选择 / 拍照裁剪 + FileProvider 授权）
- 弱网处理（NetworkMonitor 感知 / 短超时 / 退避重试 / 离线缓存兜底 / 网络恢复自愈）

---

## 源码笔记

常见组件与开源框架的源码阅读笔记沉淀在个人知识库（Flowus），与本工程配套的核心笔记：

### Android 基础

* [so库适配简单总结](https://flowus.cn/williamwu/share/6f18d2cd-9df9-4637-bdea-1d4e89919876)
* [RecyclerView 绘制流程](https://flowus.cn/williamwu/share/a20dab7f-b70c-4272-9353-b60dd832c7b2)
* [RecyclerView 缓存机制](https://flowus.cn/williamwu/share/36be3fd1-6c8d-4164-bd9a-bd8df49e7557)

### Jetpack 源码

* [Lifecycle 源码解析](https://flowus.cn/williamwu/share/fab8b772-2374-4687-ac80-746ec914dda8)
* [LiveData 源码解析](https://flowus.cn/williamwu/share/6e97c045-679e-4f16-93bf-3f5b0b35d8b4)
* [ViewModel 源码解析](https://flowus.cn/williamwu/share/a8af4987-102c-436d-89a9-4a42a483c019)

### 开源框架源码

* [OkHttp 源码解析](https://flowus.cn/williamwu/share/1fb573d6-a924-4441-a20d-2f7de2f9d195)
* [Retrofit 源码解析](https://flowus.cn/williamwu/share/c8e3e04c-d24b-49af-847d-4a8be6646e2e)
* [Glide 执行流程](https://flowus.cn/williamwu/share/fd31dd11-4bcb-45d9-8f94-772a8628b69e)
* [Glide 缓存机制](https://flowus.cn/williamwu/share/2ce6971d-2566-4fe6-ab5a-d24e98fffe80)
* [ARouter 源码解析](https://flowus.cn/williamwu/share/bd1b9ab3-c881-42aa-a209-07336402660e)
* [EventBus 源码解析](https://flowus.cn/williamwu/share/55d699dd-2728-4e68-b2c8-b3d3db9d89a1)
* [LeakCanary 源码解析](https://flowus.cn/williamwu/share/3dab5ccc-2d12-45f7-83a4-828ce87504e)

---

## 开发规范

- **提交信息**：遵循 Conventional Commits（`<type>(<scope>): <subject>`），由 `tools/commit-msg` 自动校验
- **质量门禁**：`./tools/install-git-hooks.sh` 安装钩子，提交时校验提交信息格式，推送时执行 `spotlessCheck` 与变更模块 `lintProdDebug`
- **代码规范**：Spotless + ktlint，执行 `./gradlew spotlessApply` 自动格式化
- **测试体系**：Turbine + 手写测试替身的单测（样板 `module_reactive`）、测试命名 Lint 规则（`lint` 模块强制 `被测对象_场景_预期结果`）、Roborazzi 截图回归（样板 `module_compose`），详见 `docs/02-engineering/testing.md`
- **工程化实践**：基于 Now in Android 的构建与版本治理、测试三支柱、性能基准（Macrobenchmark + Baseline Profile）与门禁防御，详见 `docs/02-engineering/engineering.md`（总览）与 `docs/02-engineering/engineering-build.md`（分册）
- **Flutter 侧**：`fvm flutter analyze` 保持零 warning / 零 error，测试走 `fvm flutter test`；Android 侧本地验证默认 `-PenableFlutter=false`。子仓契约见 [flutter/flutter_demo/AGENTS.md](flutter/flutter_demo/AGENTS.md)
- **注释语言**：代码注释与文档默认使用中文
- 完整技术文档导航详见 [docs/README.md](docs/README.md)，专项规范见 [docs/01-rules/README.md](docs/01-rules/README.md)（delivery / structure / showcase / style / engineering / templates / design / git）与 `docs/02-engineering/engineering.md`、`docs/03-architecture/architecture.md`

---

## License

个人学习项目，欢迎参考 / fork / 提 Issue。
