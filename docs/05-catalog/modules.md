# 功能模块（modules/）

> 每个模块有独立的入口 Activity，通过 ARouter 路由导航。

## 目录结构

项目采用两级目录结构，按技术领域分组：

```
目录页面 (DirectoryActivity)
├── UI 交互
│   ├── 控件：标准控件、自定义控件、第三方控件
│   ├── 导航：Tab 导航
│   ├── 动画：原生动画与第三方动画库（PAG、Lottie、Rive、SVGA、VAP）
│   ├── 内容渲染：Markdown 渲染与 AI 流式交互
│   └── 数据可视化：MPAndroidChart（折线 / 柱状 / 饼图 / 雷达）
├── 多媒体
│   ├── 图片加载：Coil、Glide、lib_image_loader
│   ├── 相机采集：CameraX 拍照 / 录像
│   └── 图像处理：Graphics（原生 RenderEffect / RenderScript 图像渲染与图形计算）、GPUImage（GPU 实时滤镜处理）
├── 网络通信
│   ├── HTTP 请求：HTTP 网络请求（基础、OkHttp、Retrofit、RxRetrofit、Ktor）
│   ├── Socket 通信：WebSocket & TCP Socket
│   └── 消息队列：MQTT（发布 / 订阅）
├── 数据存储
│   ├── 数据库：Room、ObjectBox
│   └── 键值存储：DataStore、MMKV
├── 系统能力
│   ├── 系统原生：异步处理、任务调度、组件交互、系统服务
│   ├── 安全：Android Keystore 密钥管理与 ECDSA 签名
│   └── 跨进程通信：AIDL、Messenger
├── AI 与机器学习
│   └── 端侧推理：LiteRT（原 TensorFlow Lite）
├── 架构与工程
│   ├── 架构模式：MVP、MVVM、MVI
│   ├── 依赖注入：Hilt、Koin
│   ├── 事件通信：事件总线
│   ├── 响应式编程：Reactive（Flow / RxJava 操作符对照）
│   └── 性能优化
├── Kotlin & Jetpack
│   ├── 语言特性：Kotlin
│   └── Jetpack 组件
├── Compose & Flutter
│   └── Compose、Flutter
└── Sample & Feature
    └── 技术示例、业务功能
```

## 模块总览

> 下表按 [DirectoryActivity](../../basic/basic_shared/src/main/java/com/example/william/my/basic/basic_shared/category/DirectoryActivity.kt) 的一级分类顺序排列，与 `Category.kt` 中的分类定义保持一致。

| 分类 | 模块 | 职责 | 入口 Activity | 路由前缀 |
|------|------|------|--------------|---------|
| UI 交互 | module_widget | 标准控件 | WidgetMainActivity | /Widget |
| UI 交互 | module_widget_custom | 自定义控件 | WidgetCustomMainActivity | /WidgetCustom |
| UI 交互 | module_widget_thirdparty | 第三方 UI 库 | WidgetThirdpartyMainActivity | /WidgetThirdparty |
| UI 交互 | module_chart | 数据可视化图表（MPAndroidChart） | ChartMainActivity | /Chart |
| UI 交互 | module_tab | Tab 导航 | TabMainActivity | /Tab |
| UI 交互 | module_anim | 动画（原生与第三方） | AnimMainActivity | /Anim |
| UI 交互 | module_markdown | Markdown 渲染与 AI 流式交互 | MarkdownMainActivity | /Markdown |
| 多媒体 | module_image_loader | 图片加载 | ImageLoaderMainActivity | /ImageLoader |
| 多媒体 | module_media | 多媒体（相机采集） | MediaMainActivity | /Media |
| 多媒体 | module_graphics | 原生图像渲染与特效（RenderEffect / RenderScript） | GraphicsMainActivity | /Graphics |
| 多媒体 | module_gpuimage | GPU 图像滤镜处理（GPUImage） | GpuImageMainActivity | /GpuImage |
| 网络通信 | module_http | HTTP 网络请求（含 Ktor） | HttpMainActivity | /Http |
| 网络通信 | module_sse | SSE 流式推送 | SseMainActivity | /SSE |
| 网络通信 | module_socket | WebSocket & TCP Socket | SocketMainActivity | /Socket |
| 网络通信 | module_mqtt | MQTT 发布 / 订阅 | MqttMainActivity | /Mqtt |
| 网络通信 | module_bluetooth | 蓝牙通信（BLE 客户端） | BluetoothMainActivity | /Bluetooth |
| 数据存储 | module_database | 数据库 | DatabaseMainActivity | /Database |
| 数据存储 | module_storage | 存储 | StorageMainActivity | /Storage |
| 系统能力 | module_async | 异步处理 | AsyncMainActivity | /Async |
| 系统能力 | module_component | 组件交互 | ComponentMainActivity | /Component |
| 系统能力 | module_system_service | 系统服务（通知 / 权限 / 悬浮窗 / 时区监视器） | SystemServiceMainActivity | /SystemService |
| 系统能力 | module_security | 安全（Android Keystore 密钥管理与签名） | SecurityMainActivity | /Security |
| 系统能力 | module_scheduler | 后台任务调度 | SchedulerMainActivity | /Scheduler |
| 系统能力 | module_ipc | 跨进程通信 | IpcMainActivity | /Ipc |
| AI 与机器学习 | module_ml | 机器学习（LiteRT） | MlMainActivity | /Ml |
| 架构与工程 | module_arch | 架构模式 | ArchMainActivity | /Arch |
| 架构与工程 | module_di | 依赖注入 | DiMainActivity | /Di |
| 架构与工程 | module_router | 组件化路由（ARouter vs 自研路由） | RouterMainActivity | /Router |
| 架构与工程 | module_event | 事件总线 | EventMainActivity | /Event |
| 架构与工程 | module_reactive | 响应式编程 | ReactiveMainActivity | /Reactive |
| 架构与工程 | module_performance | 性能优化 | PerformanceMainActivity | /Performance |
| Kotlin & Jetpack | module_kotlin | Kotlin 特性 | KotlinMainActivity | /Kotlin |
| Kotlin & Jetpack | module_jetpack | Jetpack 组件 | JetpackMainActivity | /Jetpack |
| Compose & Flutter | module_compose | Compose UI | ComposeMainActivity | /Compose |
| Compose & Flutter | module_flutter | Flutter 集成 | FlutterMainActivity | /Flutter |
| Sample & Feature | module_sample | 技术示例 | SampleMainActivity | /Sample |
| Sample & Feature | module_feature | 业务功能 | FeatureMainActivity | /Feature |

---

## 模块详情

### module_widget（标准控件）

演示 Android 标准 UI 组件。

| Activity | 功能 |
|----------|------|
| WidgetMainActivity | 模块入口，导航到标准控件示例页面 |
| AppBarActivity | AppBarLayout + CollapsingToolbarLayout + TabLayout |
| DialogActivity | AlertDialog、DatePickerDialog、DialogFragment |
| PopWindowActivity | PopupWindow 弹窗 |
| FlexBoxActivity | FlexboxLayoutManager 弹性布局 |
| RecyclerViewActivity | RecyclerView 多种 LayoutManager |
| RecyclerViewNestedActivity | RecyclerView 嵌套滚动 |
| ViewFlipperActivity | ViewFlipper 翻转切换 |
| ViewPagerActivity | ViewPager 翻页 |
| ViewPager2Activity | ViewPager2 + TabLayoutMediator |
| WebViewActivity | WebView 配置、JS 交互、SSL 处理 |

---

### module_widget_custom（自定义控件）

演示项目自定义实现的 UI 控件。

| Activity | 功能 |
|----------|------|
| WidgetCustomMainActivity | 模块入口，导航到自定义控件示例页面 |
| AlertDialogActivity | 自定义 IosAlertDialog/BottomSheetDialog |
| CustomPopWindowActivity | 自定义 PopupWindow 封装 |
| BlurViewActivity | 自定义高斯模糊控件 |
| InfiniteImageActivity | 无限循环图片控件 |
| MarqueeViewActivity | 自定义跑马灯滚动控件 |
| Sensor3DActivity | 3D 传感器倾斜控件 |
| SpinnerActivity | 自定义下拉选择器控件 |
| TitleBarActivity | 自定义标题栏控件 |
| VerifyCodeActivity | 自定义验证码输入控件 |
| NinePatchActivity | 九宫格拉伸图片控件 |

---

### module_widget_thirdparty（UI 库）

演示第三方 UI 控件库。集中展示可复用的 View/ViewGroup 控件、复合 UI 选择器库（如 PhotoView 图片手势缩放 View、PictureSelector 图片选择器）以及第三方页面多状态管理框架（LoadSir）。

> 第三方图表库 MPAndroidChart 已独立为 `module_chart`（数据可视化），不再属于本模块。

| Activity | 功能 |
|----------|------|
| WidgetThirdpartyMainActivity | 模块入口，导航到各 UI 库示例页面 |
| BannerActivity | Youth Banner 轮播图 |
| BarrageActivity | Barrage 弹幕引擎（View→Bitmap 轨道绘制，DMTextureView / DMSurfaceView） |
| CountdownActivity | CountdownView 倒计时 |
| PhotoViewActivity | PhotoView 图片手势缩放 |
| ShadowLayoutActivity | ShadowLayout 阴影布局 |
| SwipeLayoutActivity | AndroidSwipeLayout 侧滑 |
| RealtimeBlurViewActivity | RealtimeBlurView 实时模糊 |
| CityPickerActivity | CityPicker 城市选择器 |
| PickerViewActivity | Android-PickerView 滚动选择器 |
| PictureSelectorActivity | PictureSelector 图片选择器 |
| LoadSirActivity | LoadSir 多状态页面管理（Loading / Error / Success 切换与点击重试） |
| LoadSirFragmentActivity | LoadSir 在 Fragment 场景下的多状态管理与布局复用 |

---

### module_chart（数据可视化图表）

演示 Android 生态最主流的原生图表库 MPAndroidChart。以 `Chart` 基类衍生出的图表视图（LineChart / BarChart / PieChart / RadarChart）配合 `DataSet` 数据模型、`MarkerView` 悬浮提示与 `Highlight` 高亮机制，完成图表渲染与用户交互。

| Activity | 功能 |
|----------|------|
| ChartMainActivity | 模块入口，导航到基础图表与全景联动看板示例页面 |
| MPLineChartActivity | MPAndroidChart 折线图（双曲线收支对比、Cubic 贝塞尔平滑、渐变面积填充与 MarkerView 联动） |
| MPBarChartActivity | MPAndroidChart 柱状图（季度目标 vs 实际销售额分组柱状图、柱顶圆角与达成率联动） |
| MPPieChartActivity | MPAndroidChart 饼图（成本预算环形甜甜圈图、中心总额标注与扇区触控外扩动画） |
| MPRadarChartActivity | MPAndroidChart 雷达图（六维技术能力评估模型、双数据集半透明覆盖与顶点评级） |
| MPChartLinkageActivity | MPAndroidChart 多图表全景联动看板（时间轴主控折线图联动部门柱状图与渠道饼图） |

> 同类主题的 Compose Canvas 自绘图表见 `module_compose` 的 LineChart / BarChart / PieChart / RadarChart / ChartLinkage 五个页面。

---

### module_tab（Tab 导航）

演示 Fragment + Tab 导航的多种实现方式。

| Activity | 功能 |
|----------|------|
| TabMainActivity | 模块入口，导航到多种 Tab 导航实现页面 |
| TabHostActivity | FragmentTabHost 选项卡 |
| FrameLayoutTabActivity | FrameLayout + RadioGroup Tab |
| ViewPagerTabActivity | ViewPager + NoScrollViewPager + RadioGroup 联动 |
| ViewPager2TabActivity | ViewPager2 + RadioGroup 联动 |
| BottomNavigationActivity | BottomNavigation + Fragment（底部导航栏） |
| FlycoTabLayoutActivity | FlycoTabLayout 标签页（Sliding / Common / Segment 三种样式） |

---

### module_anim（动画）

演示 Android 原生动画机制与第三方动画库（Lottie、Rive、SVGA、PAG、VAP）。

源码分包：`activity/system/`（系统原生：属性动画与过渡动画）、`activity/thirdparty/`（第三方库：Lottie / Rive / SVGA / PAG / VAP）。

| Activity | 功能 |
|----------|------|
| AnimMainActivity | 模块入口，导航到原生动画与第三方动画库页面 |
| ObjectAnimatorActivity | ObjectAnimator 属性动画（透明度/旋转/缩放/平移） |
| AnimatorSetActivity | AnimatorSet 动画组合（顺序/同时/Builder 编排） |
| ValueAnimatorActivity | ValueAnimator 差值动画 + 插值器对比 + ViewPropertyAnimator |
| TransitionFirstActivity | 视图过渡动画（ChangeBounds/Fade/Slide/AutoTransition） |
| TransitionSecondActivity | 视图过渡动画目标页 |
| LottieActivity | Lottie 动画播放器 |
| SvgaActivity | SVGA 动画播放器（与 Lottie / Pag 平行） |
| SvgaImageActivity | SVGA 动态图片插入（SVGADynamicEntity 按 imageKey 替换图槽并居中裁切对齐） |
| PagPlaybackActivity | PAG 播放（PAGFile.Load → setComposition → play，无限循环） |
| PagImageActivity | PAG 替换图像（PAGImage 灌入图片槽，含相册选图与还原原图） |
| PagTextActivity | PAG 替换文字（PAGText 取副本 → 改字段 → replaceText 回灌，分槽独立改写） |
| PagLayerActivity | PAG 图层属性（PAGLayer 通用属性：setMatrix / setAlpha / setVisible / setStartTime，批量作用于顶层子图层） |
| PagCompositionActivity | PAG 渲染树组合（PAGComposition.Make + addLayer / swapLayerAt / setLayerIndex / removeLayer 组合两个素材） |
| VapActivity | VAP Alpha 视频动画（AnimView 硬解播放 + IFetchResource 按 srcTag 融合图文，setLoop 次数倒计时） |
| RiveActivity | Rive 矢量动画与状态机（View 轨道 RiveAnimationView：setRiveResource 装载 skills.riv，play/pause/reset + setNumberState 切 Level 输入） |

PAG 五页与 SVGA 同构，按 **能力**切分，共用 `anim_layout_pag_lab.xml`
骨架：`PAGView` 铺满容器作为纯渲染画布，页面上不放标题、说明与读数面板；底部 `buildList` 每项直连一个库 API
（`replaceImage` / `replaceText` / `setMatrix` / `addLayer` 等），不做业务包装层。播放页不挂操作项，只做加载与循环播放。
页面名称由入口列表承载，槽位数、tagLevel 这类排障信息记在各页类头注释，加载失败提示走 Toast。

五页的分工：前三页（播放 / 替换图像 / 替换文字）与 SVGA 对齐，改的是**内容与槽位**；后两页改的是
**图层自身与渲染树结构**。「图层属性」页用 0 槽位素材即可演示——属性定义在 `PAGLayer` 基类上，与图层类型无关；
「渲染树组合」页依赖 `PAGFile extends PAGComposition`，把多个素材拼成一棵渲染树。这两轴 **SVGA 无对应 API**
（`SVGADynamicEntity` 的公开接口只有 `setDynamicImage` / `setDynamicText` / `setHidden` / `setDynamicDrawer` 等按
`imageKey` 的内容替换，`SVGAVideoEntity.spriteList` 为 internal，拿不到图层数组，因而没有图层属性与图层树入口），
故不补 SVGA 平行页。

> **能力边界**：官方文档明确 PAG Community Edition 不支持音视频内容。社区版可读 `numVideos()`
> 与 `getVideoRanges()`，但没有 `replaceVideo`，对视频层只能 `replaceImage` 塞静态图；真正替换视频内容、
> 播放音频、导出视频均需企业版（`PAGMovie` / `PAGAudioReader` / `PAGMovieExporter`，包名带 movie 后缀）。
> 这条边界记在 `PagPlaybackActivity` 类头注释里，页面不提供视频替换入口。

VAP 页接入 MIT 开源版（`io.github.tencent:vap`，素材取自官方 demo）：MP4 分区存储 Alpha，
`AnimView` 硬解后 OpenGL 合成透明帧；`IFetchResource` 按 srcTag 供给融合图文。`setLoop` 是剩余次数
倒计时，无 PAG 式 `-1` 无限循环；`stopPlay` 异步生效，切换素材在 `onVideoComplete` 中接力起播。
官方已转向需 License 的 Vap Pro 商业 SDK，本仓不接入。

---

### module_markdown（Markdown 渲染与 AI 流式交互）

演示原生高性能 Markdown 渲染、Prism4j 多语言代码高亮、打字机流控与大模型 AI 聊天流式交互。

| Activity | 功能 |
|----------|------|
| MarkdownMainActivity | 模块入口，导航到 Markdown 渲染与 AI 交互各示例页面 |
| MarkwonBasicActivity | Markwon 原生高性能 Markdown 渲染（基础排版、GFM 表格、任务清单、HTML、图片与自定义主题） |
| MarkwonHighlightActivity | Prism4j 多语言代码语法高亮（Kotlin / Java / Python / JS / SQL / Shell / C++、Darkula 与 Light 主题、协程异步高亮） |
| StreamTypewriterActivity | 流式 Markdown 打字机与未闭合语法容错（TypewriterEngine 自适应时钟、MarkdownStreamFixer 自动补齐、呼吸光标与突发推流） |
| AiChatActivity | AI 流式对话完整实战（RecyclerView Payload 局部增量刷新、智能吸底滚动、手势打断与悬浮回底、多轮对话与代码复制） |

---

### module_image_loader（图片加载）

图片加载专项模块，集中展示 Coil、Glide 以及项目级 `lib_image_loader` 网络图片管道与加载引擎封装（图片手势缩放 UI 控件 PhotoView 归入 `module_widget_thirdparty`）。

| Activity | 功能 |
|----------|------|
| ImageLoaderMainActivity | 模块入口，导航到各个图片加载器示例页面 |
| CoilActivity | Coil 3 原生加载（基础 / crossfade / placeholder / error） |
| GlideActivity | Glide 4 原生加载（circleCrop / RoundedCorners / centerCrop / crossFade） |
| LibImageLoaderActivity | `lib_image_loader` 统一封装（IImageLoader 接口 + Coil / Glide 内核无感切换） |

---

### module_media（多媒体 / 相机采集）

演示 Android 原生底层多媒体能力（硬件/系统 API），按用例（UseCase）拆分为独立示例页。第三方图片选择器（如 PictureSelector）归入 `module_widget_thirdparty`。

| Activity | 功能 |
|----------|------|
| MediaMainActivity | 模块入口，导航到拍照、录像示例页面 |
| MediaPhotoActivity | CameraX 拍照（ImageCapture 用例：预览取景 + 单张照片捕获） |
| MediaVideoActivity | CameraX 录像（VideoCapture 用例：多级分辨率回退 + 录像回放） |

---

### module_graphics（原生图像渲染与特效）

演示 Android 原生底层图形图像处理、着色器与渲染特效（RenderEffect / RenderScript）。

| Activity | 功能 |
|----------|------|
| GraphicsMainActivity | 模块入口，导航到原生图像渲染与图形计算特效页面 |
| RenderEffectActivity | RenderEffect 渲染效果（Android 12+，View 模糊与 HardwareRenderer 离屏渲染） |
| RenderScriptActivity | RenderScript 图像处理（已废弃，历史参考） |

---

### module_gpuimage（GPU 图像滤镜处理）

演示移植自 iOS GPUImage 的 Android OpenGL ES 实时图像滤镜库（GPUImageView + GPUImageFilter 子类，内置滤镜 shader 与 iOS 版保持一致）。

| Activity | 功能 |
|----------|------|
| GpuImageMainActivity | 模块入口，导航到滤镜预览、参数调节、滤镜链、相机实时帧、滤镜拍照与录像页面 |
| GpuImageFilterActivity | 滤镜实时预览（GPUImageView `setImage` 载入 assets/相册图片、`setFilter` 切换 16 种滤镜、后台 `capture()` 取帧保存相册） |
| GpuImageAdjustActivity | 滤镜参数实时调节（亮度/对比度/饱和度/伽马/曝光/色相/锐度/像素化/色调分离 9 种参数 setter 连续调节） |
| GpuImageGroupActivity | GPUImageFilterGroup 多级滤镜链（两级滤镜串联，FBO 离屏过渡渲染） |
| GpuImageCameraFilterActivity | 相机实时帧滤镜（CameraX `ImageAnalysis` 连续取帧 → `GPUImageRenderer#onPreviewFrame` 上传纹理 → 16 种滤镜逐帧渲染，不产出文件） |
| GpuImagePhotoActivity | 全像素滤镜拍照（CameraX `ImageCapture` 拍摄全分辨率原图，由 `GPUImage` 离屏渲染管线应用 OpenGL 滤镜后无损保存相册） |
| GpuImageCameraEffectActivity | CameraX 特效滤镜录像（CameraX 1.3+ `CameraEffect` + `SurfaceProcessor` 注入硬件滤镜 Shader，输出端直通 PreviewView 与 VideoCapture，支持带滤镜的高清 MP4 录像与实时回放） |
| GpuImageCodecRecordActivity | 经典 EGL + MediaCodec 滤镜录像（`GLSurfaceView` 渲染线程双 EGLSurface 切换，直通 `MediaCodec.InputSurface` H.264 视频硬编，搭配 AudioRecord AAC 音频硬编与 MediaMuxer 混流录制 MP4 与实时回放） |

---

### module_http（HTTP 网络请求）

集中演示基础 HTTP 客户端（HttpURLConnection、Volley）、OkHttp、Retrofit（Call/协程/RxJava）以及 Rx 动态请求与文件传输。方法族页统一覆盖 GET / POST Form / POST JSON / POST Raw / POST Multipart 与客户端配置轴；实际请求页统一基于 `BasicResponseActivity` 内联展示响应、日志与原位更新进度。

| Activity | 功能 |
|----------|------|
| HttpMainActivity | 模块入口，导航到各个 HTTP 请求示例页面 |
| HttpURLActivity | HttpURLConnection 原生网络请求（GET / Form / JSON / Raw / Multipart 与连接超时配置） |
| VolleyActivity | Volley HTTP 请求（GET / Form / JSON / Raw / Multipart 与 Header/Tag 配置） |
| OkHttpActivity | `lib_okhttp` 与 OkHttp 原生请求（GET / FormBody / JSON / Raw / MultipartBody 与 DSL Client 配置） |
| RetrofitCallActivity | Retrofit 原生 `Call` 请求（GET / Form / JSON / Raw / Multipart 与 Client 配置） |
| RetrofitCallDslActivity | `lib_retrofit` DSL 与 `createApi`（GET / Form / JSON / Raw / Multipart 与 DSL Client 配置） |
| RetrofitCoroutineActivity | Retrofit 协程挂起函数原生调用（GET / Form / JSON / Raw / Multipart 与 Client 配置） |
| RetrofitCoroutineDslActivity | `lib_retrofit` DSL 与协程挂起函数（GET / Form / JSON / Raw / Multipart 与 DSL Client 配置） |
| RetrofitRxActivity | Retrofit RxJava 原生订阅与页面销毁释放示例（GET / Form / JSON / Raw / Multipart 与 Client 配置） |
| RetrofitRxDslActivity | `lib_retrofit_rx` `rxRetrofit` + `createRxApi`（GET / Form / JSON / Raw / Multipart 与 DSL Client 配置） |
| RxRequestActivity | `lib_rx_request` 动态请求（GET / Form / JSON / Raw / Multipart / PUT 与 Client 配置） |
| RxDownloadActivity | 基于 `BasicResponseActivity` 直接展示单任务 Builder、并发队列 Builder、统一 `RxDownloadCallback`、原位更新进度和 `File` 目录清理 |
| RxUploadActivity | 基于 `BasicResponseActivity` 直接展示 `addFile` / `addFiles` 单多文件 Multipart 上传、`RxUploadCallback`、同步创建少量示例文件和 `File` 目录清理 |
| KtorActivity | Ktor 原生 HttpClient（OkHttp Engine：GET / Form / JSON / Raw / Multipart 与 Client 插件配置） |
| KtorClientActivity | `lib_ktor` 项目级 Ktor 客户端（GET / Form / JSON / Raw / Multipart / PUT Form 与 DSL 配置） |

---

### module_sse（SSE 流式传输 / DeepSeek AI 对话）

演示 Server-Sent Events (SSE) 协议在现代 AI 大模型（DeepSeek 官方 API）对话场景下的单次流式请求与响应落地，包含 OkHttp SSE（普通版本、RxJava 封装版本、Coroutines Flow 封装版本）与 Ktor SSE（普通版本、Coroutines Flow 封装版本）。

| Activity | 功能 |
|----------|------|
| SseMainActivity | 模块入口，导航到 OkHttp / Ktor SSE 流式示例页面 |
| OkHttpSseClientActivity | OkHttp SSE Listener 回调（页面 Prompt 输入 POST + 下行 Token 流监听 / Cancel 注销） |
| OkHttpSseClientRxActivity | OkHttp SSE RxJava（POST Observable + 下行监听 / Dispose 注销） |
| OkHttpSseClientFlowActivity | OkHttp SSE Coroutines Flow（POST Flow + 下行监听 / Job 取消注销） |
| KtorSseClientActivity | Ktor SSE Listener 回调（页面 Prompt 输入 POST + 下行 Token 流监听 / Cancel 注销） |
| KtorSseClientFlowActivity | Ktor SSE Coroutines Flow（POST Flow + 下行监听 / Job 取消注销） |

---

### module_socket（WebSocket & TCP Socket）

演示 WebSocket/TCP 通信库的使用，包含 OkHttp WebSocket、Java-WebSocket 和 Netty TCP 三种方案。

| Activity | 功能 |
|----------|------|
| SocketMainActivity | 模块入口，导航到 WebSocket / TCP Socket 各方案示例页面 |
| OkHttpWebSocketClientActivity | OkHttp WebSocket Listener（Connect / Send / 应用层心跳 / Disconnect） |
| OkHttpWebSocketClientRxActivity | OkHttp WebSocket RxJava（Connect / Send / 应用层心跳 / Disconnect） |
| OkHttpWebSocketClientFlowActivity | OkHttp WebSocket Flow（Connect / Send / 应用层心跳 / Disconnect） |
| JavaWebSocketClientActivity | Java-WebSocket Listener（Connect / Send / 自动重连策略 / Disconnect） |
| JavaWebSocketClientRxActivity | Java-WebSocket RxJava（Connect / Send / 自动重连策略 / Disconnect） |
| JavaWebSocketClientFlowActivity | Java-WebSocket Flow（Connect / Send / 自动重连策略 / Disconnect） |
| NettyTcpSocketClientActivity | Netty TCP Listener（本地服务端启停 + Connect / Send / 状态 / Disconnect） |
| NettyTcpSocketClientRxActivity | Netty TCP RxJava（本地服务端启停 + Connect / Send / 状态 / Disconnect） |
| NettyTcpSocketClientFlowActivity | Netty TCP Flow（本地服务端启停 + Connect / Send / 状态 / Disconnect） |

服务端 Service：

| Service | 功能 | 默认端口 |
|---------|------|----------|
| JavaWebSocketServerService | Java-WebSocket 服务端 | 5566 |
| NettyWebSocketServerService | Netty TCP 服务端 | 5567 |

---

### module_mqtt（MQTT 发布 / 订阅）

演示 MQTT（Message Queuing Telemetry Transport）发布/订阅消息队列协议，使用 EMQX 公共 Broker，提供两种客户端实现对比。

| Activity | 功能 |
|----------|------|
| MqttMainActivity | 模块入口，导航到两个 MQTT 客户端示例页面 |
| HiveMqClientActivity | HiveMQ MQTT Client（Connect / Subscribe 下行 / Publish QoS 0-2 / 连接状态 / Disconnect） |
| PahoServiceClientActivity | Paho Android Service（Connect / Subscribe 下行 / Publish QoS 0-2 / 服务内置重连状态 / Disconnect） |

---

### module_bluetooth（蓝牙通信）

演示低功耗蓝牙（Bluetooth Low Energy, BLE）客户端开发，包含原生 SDK、Nordic 官方库、FastBle 链式封装与 RxAndroidBle 响应式流四套方案对比。

| Activity | 功能 |
|----------|------|
| BluetoothMainActivity | 模块入口，导航到四大技术方案页面 |
| BleNativeScanActivity | 原生 BLE 扫描（动态权限、扫描模式、RSSI 实时更新与广播数据解析） |
| BleNativeConnectActivity | 原生 BLE 连接与 GATT 交互（服务发现、MTU 协商、读写特征与 Notify 订阅） |
| BleNativeQueueActivity | 原生 BLE 协程队列与分包传输（解决并发冲突、Channel 串行排队与大包 Chunking） |
| BleNordicScanActivity | Nordic 扫描过滤对照（系统 BluetoothLeScanner + Nordic 规范 UUID） |
| BleNordicConnectActivity | Nordic BLE 连接与挂起调用（BleManager 状态机、suspend 读写、Notify 订阅与断开释放） |
| BleNordicTransferActivity | Nordic BLE 传输原理示意（.split() 分包与 .merge() 拼包本地演算） |
| BleFastScanActivity | FastBle 链式扫描与规则过滤（BleScanRuleConfig 配置与单例扫描） |
| BleFastConnectActivity | FastBle 连接与读写（MTU / Read / Write / Notify / 大包分包进度 / 断开） |
| BleRxScanActivity | RxAndroidBle 响应式扫描与过滤（Observable 数据流、RxJava 操作符流控） |
| BleRxConnectActivity | RxAndroidBle 响应式连接（establishConnection / MTU / 读写 Notify / 大包写入 / dispose） |

---

### module_database（数据库）

演示 Android 关系型 / 对象型数据库方案。

| Activity | 功能 |
|----------|------|
| DatabaseMainActivity | 模块入口，导航到 Room、ObjectBox 示例 |
| RoomActivity | Room（Insert / Batch / Update / Query / Flow 观察 / Rx 查询 / Delete All；与 ObjectBox 平行轴） |
| ObjectBoxActivity | ObjectBox（put / 批量 put / 覆盖更新 put upsert / 查询 / LiveData 观察 / removeAll；与 Room 平行轴） |

---

### module_storage（存储）

演示 Android 键值存储方案。

| Activity | 功能 |
|----------|------|
| StorageMainActivity | 模块入口，导航到 DataStore、MMKV 示例 |
| DataStoreActivity | DataStore（Preferences 自由键值 + Proto 偏好对象：写入 / Flow 观察 / updateData 事务 / 枚举与 repeated 字段 / 清空；与 MMKV 平行轴） |
| MMKVActivity | MMKV（写入 / 读取 / 批量 / 删除 / clearAll / ByteArray 特有；与 DataStore 平行轴） |

---

### module_async（异步处理）

演示 Android 线程/协程层面的异步机制。

| Activity | 功能 |
|----------|------|
| AsyncMainActivity | 模块入口，导航到异步演示页面 |
| AsyncTaskActivity | AsyncTask 异步任务 |
| HandlerThreadActivity | HandlerThread 线程间通信 |

---

### module_component（组件交互）

演示 Android 原生四大组件与 Jetpack 现代交互契约机制（原生三大组件：Broadcast / Service；Jetpack 交互契约：ActivityResultContracts / OnBackPressedDispatcher；ContentProvider 启动初始化详见 `module_performance`）。

| Activity | 功能 |
|----------|------|
| ComponentMainActivity | 模块入口，导航到组件交互与系统能力示例页面 |
| BroadcastActivity | BroadcastReceiver 广播注册与发送 |
| ActivityResultActivity | ActivityResultContracts 新版结果回调 API |
| ActivityResultActivity2 | ActivityResultActivity 的目标页 |
| OnBackPressedActivity | OnBackPressedDispatcher 返回键拦截 |
| ServiceActivity | Service 绑定（bindService）与前台服务 |

---

### module_system_service（系统服务）

演示 Android 系统级服务。示例页按「通知 / 权限 / 悬浮窗」三个主题分包于 `activity/` 下。

| Activity | 功能 |
|----------|------|
| SystemServiceMainActivity | 模块入口，导航到通知、权限与悬浮窗示例页面 |
| NotificationActivity | NotificationChannel 通知渠道创建与通知发送 |
| JetpackPermissionActivity | 运行时权限申请（Jetpack ActivityResult 契约模式） |
| PermissionXActivity | 运行时权限申请（PermissionX 链式开源库模式） |
| NativeFloatWindowActivity | 系统级悬浮窗（WindowManager + TYPE_APPLICATION_OVERLAY + 拖拽 + 贴边吸附动画） |
| EasyFloatActivity | 应用内悬浮窗（EasyFloat 第三方开源库，免权限） |
| TimeZoneMonitorActivity | 系统时区监视器（ACTION_TIMEZONE_CHANGED + Flow 推流；与 NetworkMonitor 同属 Environment Monitors） |

---

### module_security（安全）

**定位：系统安全边界内的密钥与签名能力**。演示 Android Keystore 硬件级密钥管理：私钥在 TEE / StrongBox 中生成并保存，不出系统安全边界，配合 ECDSA challenge 签名支撑 challenge-response 防重放场景。

| Activity | 功能 |
|----------|------|
| SecurityMainActivity | 模块入口，导航到安全密钥示例页面 |
| SecureKeyActivity | Android Keystore 安全密钥创建与签名（密钥创建 / 信息读取 / ECDSA challenge 签名 / 删除，含安全级别与信任等级解析） |

---

### module_scheduler（后台任务调度）

演示 Android 后台任务调度，聚焦「任务调度」主题：系统原生 JobScheduler、Jetpack WorkManager，以及 Sync Worker 依赖装配平行对（ServiceLocator vs Hilt `@HiltWorker`）。

| Activity | 功能 |
|----------|------|
| SchedulerMainActivity | 模块入口，导航到 JobScheduler、WorkManager、Sync Worker 装配平行对示例页面 |
| JobSchedulerActivity | JobScheduler 定时任务调度 |
| WorkManagerActivity | WorkManager 现代化可靠后台任务调度与加急前台服务 |
| SyncWorkerParallelActivity | Sync Worker 装配平行对：`ServiceLocatorSyncWorker`（ServiceLocator 查单例）与 `HiltSyncWorker`（`@HiltWorker` 构造注入）入队与状态查询 |

---

### module_ipc（跨进程通信）

演示 Android 跨进程通信（IPC）的两种基于 Binder 的方案。

| Activity | 功能 |
|----------|------|
| IpcMainActivity | 模块入口，导航到 AIDL、Messenger 示例页面 |
| AIDLActivity | AIDL 跨进程通信（绑定、解绑、远程调用） |
| MessengerActivity | Messenger 跨进程通信（IPC） |

---

### module_ml（机器学习 / AI）

演示 Google 官方轻量级端侧推理框架 LiteRT（原 TensorFlow Lite）的核心技术链路、真实模型推理、硬件加速与落地实践。推理 API 以 **LiteRT 2.x 的 `CompiledModel`**（`com.google.ai.edge.litert.*`）为主，流式语音合成的两张 variable-tensor 图与官方一样走 `Interpreter`；覆盖官方 [litert-samples/samples/litert](https://github.com/google-ai-edge/litert-samples/tree/main/samples/litert) **顶层 9 个通用任务的全部**（视觉 3 / 文本 2 / 语音 4），实现与预处理均与官方 sample 对齐。不计入 `qualcomm/*`、`phototalk_sample_app` / `google/sample_app_tpu`（需 NPU / TPU 或 LiteRT-LM 运行时）、`semantic_similarity`（C++）、`image_generation`（iOS / macOS）与 `flutter*`（Flutter 实现）。详细技术指南参见 [ml.md](../04-domains/ml.md)。

| Activity | 功能 |
|----------|------|
| MlMainActivity | 模块入口，导航到视觉模型实战、文本模型实战、语音模型实战三节共 9 个示例页面 |
| TFLiteDigitClassifierActivity | MNIST 手写数字实时识别（自定义 FingerDrawView 画板涂鸦、画板整图拉伸到 28x28 后交给 CompiledModel 推理，模型输出末尾即 Softmax 故直接展示 0~9 置信度条形图） |
| TFLiteImageClassificationActivity | EfficientNet-Lite 图像物体分类（Lite0 输入 224x224、Lite2 输入 260x260、模型可切换且 Lite2 运行时下载、标签表为独立资产共 1000 行、输出 [1,1000] 与标签表直接下标对齐取 Top-5、切换 CPU / GPU 后端即重建引擎） |
| TFLiteImageSegmentationActivity | Selfie Multiclass 人像语义分割（256x256 [-1,1] 整图拉伸输入、[1,256,256,6] 平坦张量逐像素 argmax 解码、人像 6 类调色板、半透明色块叠加与类别占比图例） |
| TFLiteTextClassificationActivity | 文本情感分类（词表取自模型内嵌 metadata：BERT 为单列裸词、行号即 id，平均词向量为双列 token id、取第二列；支持平均词向量单输入 [1,256] 与 MobileBERT 三输入 [1,128] 两个模型、INT32 输入张量、二分类概率与耗时统计） |
| TFLiteZeroShotClassificationActivity | Laya 多语言零样本分类（29 语言提示词模板 + 主图/动作头双图串联 + 校准温度解码，按 choice / score / noul 三类问题分别呈现；模型运行时下载约 679 MB） |
| TFLiteTextToSpeechActivity | Matcha-TTS 英文语音合成（神经 G2P 文字前端 + 文本编码 / 扩散解码 / 声码器四图串联、24 kHz 播放；扩散解码器必须跑 CPU，官方标注其在 Mali ML Drift delegate 上有算子融合缺陷；模型运行时下载约 92 MB） |
| TFLiteTextToSpeechStreamingActivity | KittenTTS 流式语音合成（三张动态序列长度图，逐句生产者/消费者协程边合成边播放、首音延迟只有一句；定长 LSTM 图走 Interpreter + resetVariableTensors；模型运行时下载约 61 MB） |
| TFLiteTextToSpeechLmActivity | Qwen3-TTS 语音语言模型合成（0.6B 语音 LM：talker 28 层 + MTP 5 层 + 两段 codec 由**宿主循环串联**，16 层码本逐帧生成、KV cache ping-pong、分词器启动自检；模型运行时下载约 1.67 GB，CPU 实测 RTF ≈ 6.7 慢于实时） |
| TFLiteSpeechRecognitionActivity | 语音识别（6 个 ASR 模型可选：3 个 Parakeet + Moonshine + Whisper + Qwen3-ASR；文件 WAV / 麦克风双输入，5 秒窗口 + 2 秒重叠滚动拼接，重叠区用编辑距离对齐、未确认文本标灰；解码策略按模型名在宿主侧分派 CTC / TDT / 无状态自回归；分词器与 log-Mel 均为纯 Kotlin 实现；模型与分词器运行时下载，44 MB ~ 801 MB） |

---

### module_arch（架构模式）

演示 Android 主流架构模式（MVP、MVVM、MVI、Compose MVI 与 Offline-First & SSOT）。各架构模式在 `module_arch` 下分包并列管理，详见 [架构模式演进与选型指南](../03-architecture/architecture.md)。

| Activity | 功能 |
|----------|------|
| ArchMainActivity | 模块入口，导航到 MVP / MVVM / MVI / Compose MVI / Offline-First 架构模式示例 |
| MvpActivity | MVP 架构模式（ArticleContract + ArticlePresenter） |
| MvvmActivity | MVVM 架构模式（ArticleLiveDataViewModel + UseCase） |
| MviActivity | MVI 架构模式（StateFlow + ArticleIntent + ArticleUiEffect + ArticleFlowUseCase） |
| ComposeMviActivity | Compose MVI 架构模式（Jetpack Compose + StateFlow + SmartRefresh Compose + ArticleFlowUseCase） |
| OfflineFirstActivity | Offline-First 离线优先与 SSOT 单一数据源架构模式（Room 实体 SSOT + Proto DataStore 版本游标 + NetworkMonitor + SyncWorker；AppInit 启动时 Sync.initialize 排队） |

---

### module_di（依赖注入）

演示 Android 主流依赖注入框架（Hilt 与 Koin）的对比与实践。

| Activity | 功能 |
|----------|------|
| DiMainActivity | 模块入口，导航到 Hilt 与 Koin 示例 |
| HiltActivity | 基于 `BasicResponseActivity` 展示 Hilt 构造注入、接口绑定、第三方构建、限定符、上下文、作用域、ViewModel 及 EntryPoint |
| KoinActivity | 基于 `BasicResponseActivity` 展示 Koin 4.x DSL 声明、singleOf/factoryOf、接口绑定、具名限定符、动态传参、ViewModel 及 Scope |

---

### module_router（组件化路由）

演示经典第三方路由框架（ARouter）与自研无插件轻量路由（Hilt `@IntoMap` + 责任链拦截器）的同构对比。

| Activity | 功能 |
|----------|------|
| RouterMainActivity | 模块入口，导航到 ARouter 与 CustomRouter 横评示例 |
| ARouterActivity | 演示 ARouter `@Route` 跳转、参数传递与 `IProvider` 服务发现 |
| ARouterTargetActivity | 演示 ARouter `@Autowired` 参数注入接收 |
| CustomRouterActivity | 演示自研无插件 `AppNavigator` 跳转、责任链 `PageInterceptor` 与 Hilt 服务注入 |
| CustomRouterTargetActivity | 演示标准 Intent 参数接收 |

---

### module_event（事件总线）

演示各种事件总线实现。

| Activity | 功能 |
|----------|------|
| EventMainActivity | 模块入口，导航到各事件总线实现示例页面 |
| EventBusActivity | EventBus（Register / Unregister / 普通事件 / Sticky / 生命周期约束） |
| RxEventBusActivity | RxEventBus（Observe / Dispose / 普通事件 / Sticky / 生命周期约束） |
| LiveEventBusActivity | LiveEventBus（Observe / Cancel Job / 普通事件 / Sticky / 生命周期感知） |
| FlowEventBusActivity | FlowEventBus（Observe / Cancel Job / 普通事件 / Sticky / 生命周期感知） |

---

### module_reactive（响应式编程）

Kotlin Flow 与 RxJava 操作符对照演示，两组页面分组一一对应，便于对比学习。

| Activity | 功能 |
|----------|------|
| ReactiveMainActivity | 模块入口，导航到 Flow / RxJava 操作符对照示例页面 |
| FlowOperatorsActivity | Kotlin Flow 操作符（flowOf/asFlow 创建、map/flatMapConcat/buffer 变换、filter/take/distinct 过滤、zip/combine 组合、catch 错误降级） |
| RxJavaOperatorsActivity | RxJava 3 操作符（just/range 创建、map/flatMap/buffer 变换、filter/take/distinct 过滤、zip/concat 组合、onErrorReturn 错误恢复） |

---

### module_performance（性能优化）

演示 Android 启动与初始化、布局解析与列表渲染等多维度的性能优化与深度调度机制。

| Activity | 功能 |
|----------|------|
| PerformanceMainActivity | 模块入口，导航到启动优化、布局解析与列表复用等性能优化页面 |
| ContentProviderActivity | ContentProvider 自动初始化机制（利用 onCreate 优先时序自动捕获 Context、跨组件数据共享与多 Provider 冷启动弊端分析） |
| AppStartupActivity | Jetpack App Startup 初始化组件（单个 InitializationProvider 聚合托管、DAG 依赖拓扑排序、手动按需延迟加载与多 Provider 耗时分析） |
| AnchorTaskActivity | AnchorTask 启动任务编排调度（多线程并发 DAG 依赖流转、主/子线程池分派与 CountDownLatch 锚点阻塞卡点机制） |
| BaselineProfilesActivity | Jetpack Baseline Profiles 基线配置文件（ART 运行时 AOT 预编译提速、ProfileInstaller 本地诊断写入、CUJ 关键路径规则与 ADB 测试指令） |
| IdleHandlerActivity | IdleHandler 主线程空闲调度（单次/持续监听与延迟初始化） |
| StartupGateActivity | 启动门控演练（Layout-Ready + 5s 超时竞速与服务门闩：allowTimeout 分级放行、CompletableDeferred 多协程唤醒与异常传播，独立会话不污染进程数据） |
| StartupMetricsActivity | 启动耗时与门控统计（双轨模块耗时与 TTID/TTFD 里程碑：StateFlow 订阅进程级 StartupMetricsStore，展示 App/AppHilt 轨道、模块细分耗时、Layout-Ready 与 reportFullyDrawn 偏移及基准测试指引） |
| AsyncLayoutInflaterActivity | AsyncLayoutInflater 异步布局解析与视图预加载池 |
| LruCacheActivity | LruCache 内存缓存设计模式（Cache-Aside 回源与容量淘汰） |
| ConcatAdapterActivity | ConcatAdapter 模块化列表组合与 ViewType 隔离刷新 |
| RecycledViewPoolActivity | RecyclerView.RecycledViewPool 跨列表/Tab 共享视图池 |
| DiffUtilActivity | DiffUtil 列表差量计算与 Payload 细粒度局部刷新 |
| JankStatsActivity | JankStats + AndroidX Tracing 运行时监控（逐帧卡顿采集、PerformanceMetricsState UI 状态归因、自定义 trace section） |

---

### module_kotlin（Kotlin 特性）

演示 Kotlin 语言核心特性。

| Activity | 功能 |
|----------|------|
| KotlinMainActivity | 模块入口，导航到 Kotlin 语言特性示例页面 |
| CoroutinesActivity | Kotlin 协程（线程切换、async/await 并发、supervisorScope 异常隔离、超时取消与 CoroutineExceptionHandler） |
| FlowActivity | Kotlin Flow 数据流（冷流收集、数据变换、zip/combine 双流组合、debounce/flatMapLatest 防抖搜索、StateFlow/SharedFlow 热流与 catch/retry 重试） |
| ChannelActivity | Kotlin Channel 与回调桥接（4 种缓冲模式、produce 生产消费模型、callbackFlow 回调防漏桥接与 channelFlow 跨协程并发发射） |
| ConcurrencyActivity | Kotlin 协程高阶并发控制（Mutex 非阻塞互斥锁、Semaphore 信号量限流、select 竞速多路复用与 NonCancellable 清理保障） |
| DelegateActivity | Kotlin 委托机制（类委托、自定义 ReadWriteProperty、by lazy、observable、vetoable、by map、属性重定向与 notNull） |
| InlineActivity | Kotlin 内联函数（作用域函数 with/let/run/also/apply、reified 泛型实化、自定义扩展、noinline 与 crossinline） |
| SyntaxActivity | Kotlin 现代语法与 DSL（操作符重载 +/*/[ ]/in/invoke、中缀函数 infix fun、解构声明、密封接口 Sealed Interface 穷举与类型安全 DSL 构建器） |

---

### module_jetpack（Jetpack 组件）

承载未被具体业务/技术领域大类吸纳的**通用 Jetpack 架构与生命周期数据流组件**（不包含 UI 控件）。

> **说明**：具备明确主题的 Jetpack 组件均按「主题优先」归入对应业务/技术模块：
> - `Room` → `module_database`（数据存储）
> - `DataStore` → `module_storage`（键值存储）
> - `CameraX` → `module_media`（多媒体底层能力）
> - `Hilt` → `module_di`（依赖注入）
> - `WorkManager` → `module_scheduler`（后台任务调度）
> - `App Startup` / `Baseline Profiles` / `AsyncLayoutInflater` / `ConcatAdapter` / `DiffUtil` → `module_performance`（启动、布局与渲染性能优化）

| Activity | 功能 |
|----------|------|
| JetpackMainActivity | 模块入口，导航到 Lifecycle、Paging3 与 ViewModel 示例页面 |
| LifecycleActivity | Lifecycle 生命周期感知（DefaultLifecycleObserver、ProcessLifecycleOwner 全局前后台、repeatOnLifecycle / flowWithLifecycle 安全数据流收集） |
| PagingActivity | Paging3 分页加载 |
| ViewModelActivity | ViewModel 多种创建方式（默认 / 标准 Factory / DSL Factory，含 Fragment 作用域共享） |

---

### module_compose（Compose UI）

演示 Jetpack Compose 基础组件、运行时机制、布局与现代架构体系。

| Activity | 功能 |
|----------|------|
| ComposeMainActivity | Compose 模块入口导航页 |
| ComposeViewActivity | View 宿主中嵌入 Compose（老工程/XML 渐进式接入，配置 DisposeOnViewTreeLifecycleDestroyed 生命周期策略与双向通信） |
| AndroidViewActivity | Compose 树中嵌入原生 View（老控件/地图/视频等互操作，实现双向状态同步与生命周期托管） |
| TextActivity | Text 文本排版（Material 3 Typography 体系、AnnotatedString 富文本与超链接、SelectionContainer 选中复制与截断控制） |
| ButtonActivity | Button 交互控件（Material 3 五大按钮类型、带图标按钮、IconButton 家族、FAB 与异步加载态） |
| SelectionActivity | Selection 选择器与开关（Checkbox 与 TriStateCheckbox 三态全选联动、带状态图标 Switch、RadioButton 单选组、离散与连续 Slider 及 RangeSlider） |
| ChipActivity | Chip 标签芯片（Material 3 四大标准芯片：FilterChip 多选过滤、InputChip 输入卡片与删除、SuggestionChip 联想词、AssistChip 辅助操作及 Elevated 变体） |
| MenuActivity | Menu 弹出菜单与表单选择（DropdownMenu 标准上下文浮层、快捷键提示与 ExposedDropdownMenuBox 现代化只读下拉选择框） |
| ProgressActivity | Progress 进度指示器（LinearProgressIndicator 线性进度条、CircularProgressIndicator 圆形环状进度条、确定态/非确定态与圆角端点定制） |
| ImageActivity | Image 图像处理（ContentScale 缩放策略、CircleShape/圆角裁剪描边与 ColorFilter 着色滤镜） |
| TextFieldActivity | TextField 表单输入（输入框形态对比、FocusRequester 焦点控制、软键盘行为与格式化分段） |
| ThemeActivity | Theme 动态样式（Material 3 动态取色、深浅色模式热切换与 Typography 排版规范） |
| CanvasActivity | Canvas 原子自绘（DrawScope 原生绘图 API：点/线/矩形/圆/弧/渐变与贝塞尔路径基石） |
| RememberActivity | 状态管理（remember 组合内状态记忆、rememberSaveable 跨进程与配置变更持久化、derivedStateOf 派生状态） |
| EffectActivity | 副作用 API 体系（LaunchedEffect 挂起协程与 Key 重启、SideEffect 非挂起状态同步、DisposableEffect 生命周期注销与 rememberUpdatedState 防陈旧闭包值） |
| CompositionLocalActivity | CompositionLocal 数据穿透（隐式向下跨层级传递组合数据、compositionLocalOf 细粒度重组 vs staticCompositionLocalOf 全量重组机制对比与内置 Local 工具） |
| PerformanceActivity | Performance 性能优化（@Immutable/@Stable 稳定性注解、SideEffect 重组执行计数对比、derivedStateOf 滚动状态削峰防抖） |
| ConstraintLayoutActivity | ConstraintLayout 约束布局（ConstraintSet 引用绑定、屏障与链式排布） |
| InsetsActivity | Insets 边到边沉浸与安全区避让（Android 15+ Edge-to-Edge 规范、statusBars / navigationBars 实时高度、imePadding 软键盘平滑避让与 imeNestedScroll 连带滚动） |
| AdaptiveActivity | Adaptive 自适应布局（WindowSizeClass 断点适配、手机单栏与平板/折叠屏 List-Detail 双窗格响应式重排） |
| CollapsingTopBarActivity | CollapsingTopBar 折叠吸顶标题栏（Material 3 LargeTopAppBar、exitUntilCollapsedScrollBehavior 与 nestedScroll 嵌套视差滚动） |
| BottomSheetActivity | BottomSheet 模态底栏（Material 3 ModalBottomSheet、手势拖拽半展开/全展开与关闭联动） |
| DialogActivity | Dialog 对话框（AlertDialog 确认弹窗、自定义卡片弹窗与带 Action 的 Snackbar 浮动提示条） |
| LazyLayoutActivity | LazyLayout 列表高级进阶（stickyHeader 字母/分组吸顶悬浮标题、Modifier.animateItem 增删重排平滑动效与触底加载指示器） |
| StaggeredGridActivity | StaggeredGrid 交错瀑布流（LazyVerticalStaggeredGrid、多列与自适应列策略、滚动感知回到顶部） |
| SmartRefreshActivity | SmartRefresh 下拉刷新（LazyColumn 列表下拉刷新与上拉加载更多适配） |
| ScrollableTabActivity | ScrollableTabRow 与 HorizontalPager 联动（可滚动标签栏、分页容器双向手势联动、圆点指示器与程序化跳页） |
| AnimationActivity | Animation 声明式动画（AnimatedVisibility 出入场动效、animateContentSize 尺寸形变与 Crossfade 过渡） |
| DragGesturesActivity | 拖拽手势原语（Modifier.draggable 单轴约束拖拽与 detectDragGestures 自由全向拖拽原语） |
| TransformGesturesActivity | TransformGestures 多指复合手势（detectTransformGestures 双指缩放/旋转/平移、graphicsLayer 硬件加速矩阵变换与实时参数看板） |
| AnchoredDraggableActivity | AnchoredDraggable 锚定拖拽（多锚点磁吸吸附、列表项 Swipe-to-Reveal 侧滑露出操作项与编程式复位） |
| GuaguaCardActivity | 刮刮卡擦除实战（手势擦除与 Canvas BlendMode 图层混合遮罩动效实战） |
| NavHostActivity | Navigation 2.x 路由宿主（Navigation 2.8+ 时代：NavController 集中控制、强类型安全路由模型与编译期参数解析） |
| Nav3Activity | Navigation 3.x 声明式架构（Navigation 3.0 时代：推翻黑盒控制器，纯状态提升返回栈 SnapshotStateList 与 NavDisplay 解耦渲染） |
| NavigationBarActivity | Material 3 底部导航栏 UI（纯视觉交互组件，展示 Tab 标签切换、BadgedBox 未读角标与多返回栈联动驱动） |
| SharedElementActivity | SharedElement 共享元素转场（Compose 官方 SharedTransitionLayout、图片连续缩放与卡片平滑扩散） |
| LineChartActivity | Compose Canvas 折线图（贝塞尔平滑曲线、渐变面积填充与 pointerInput 十字吸附 Tooltip） |
| BarChartActivity | Compose Canvas 柱状图（drawRoundRect 分组圆角矩形柱、触控高亮与达成率分析） |
| PieChartActivity | Compose Canvas 环形饼图（drawArc 甜甜圈图、animateFloatAsState 扇区外扩动画与中心数字） |
| RadarChartActivity | Compose Canvas 雷达图（4 层蛛网正多边形自绘、双数据集对比与能力等级评估） |
| ChartLinkageActivity | Compose Canvas 多图表联动看板（主控时间轴状态提升、跨组件数据流与实时重组） |

---

### module_flutter（Flutter 集成）

**定位：Flutter 双栈落地的宿主模块**。以 add-to-app 方式嵌入 `flutter/flutter_demo` 子工程（Flutter Demo Catalog，**15 个顶层分组 / 148 个叶子示例页**）；模块自身只提供引擎入口与初始化装配，示例页面全部在 Flutter 侧，分组清单见 [flutter_demo/docs/demos.md](../../flutter/flutter_demo/docs/demos.md)。

| Activity | 功能 |
|----------|------|
| FlutterMainActivity | Flutter 引擎入口跳板：`/Flutter/Main` 进入后按缓存引擎启动 `FlutterActivity` 并 `finish()` 自身；同文件保留默认引擎（`createDefaultIntent()`）与新引擎（`withNewEngine()`）两种启动方式作为对照 |

- **引擎预热**：`FlutterApp` 在 Application 阶段创建 `FlutterEngine`、执行 Dart 代码预热并写入 `FlutterEngineCache`（`cached_engine_id`），入口页 `withCachedEngine()` 复用，避免每次进入 Flutter 重新冷启
- **初始化双轨**：`FlutterApp`（手动 `registerAppInit`）/ `FlutterInitImpl` + `FlutterModule`（Hilt `@FlutterInit`）与全仓 AppInit 约定一致
- **源集开关**：`-PenableFlutter=false` 时切到 `src/noFlutter`，`FlutterMainActivity` 变为提示开启 Flutter 的占位页，且模块不依赖 `:flutter` 子工程

---

### module_sample（技术示例）

**定位：技术技巧与底层探索**。收纳不依赖特定业务场景的单点技术技巧、底层 API 机制探索与实验性代码（如 Hook 反射、自定义 Typeface 等），保持轻量独立，不污染通用架构模块。

| Activity | 功能 |
|----------|------|
| SampleMainActivity | 模块入口，导航到技术技巧示例页面 |
| HookActivity | View Hook 反射技术 |
| TypefaceActivity | 自定义字体加载（Typeface.createFromAsset） |

---

### module_feature（业务功能）

**定位：实战业务场景脱敏**。收纳从公司真实商业项目中抽离、脱敏出的典型复合业务场景（如抽奖转盘、麦位动画等），展示端到端的真实业务落地能力（UI + 业务逻辑 + 状态联动），不追求强行抽象为纯通用控件。

| Activity | 功能 |
|----------|------|
| FeatureMainActivity | 模块入口，导航到抽奖转盘、麦位动画、图片裁剪与弱网处理示例页面 |
| TurntableActivity | 转盘抽奖（旋转动画） |
| MicAnimationActivity | 麦位动画（自定义 LayoutManager） |
| CropActivity | 图片裁剪（Intent 调用系统裁剪，支持图库选择与拍照） |
| WeakNetworkActivity | 弱网处理（NetworkMonitor 感知 / 短超时 / 退避重试 / 离线缓存兜底 / 网络恢复自愈） |
