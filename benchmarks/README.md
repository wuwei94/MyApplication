# `:benchmarks`

## 模块介绍
本模块遵循 Google 官方 `Now in Android` 与 AndroidX 性能优化最佳实践，基于 **Jetpack Macrobenchmark** 与 **Baseline Profile** 体系构建：
1. **BaselineProfileGenerator**：自动生成 `baseline-prof.txt` 基线配置文件（含 `includeInStartupProfile = true` 启动 Profile），供应用打包时做 AOT 预编译，显著优化冷启动时间（30%+）与消除界面滑动掉帧。采集旅程覆盖「冷启动首页 → 等目录列表出现 → 点击『UI 交互』进入二级页并等列表出现 → 轻微上下滑动 → 返回首页」完整 CUJ 主路径。
2. **StartupBenchmark**：量化评估应用冷启动性能，提供 **首屏门控开/关（`startup_gate_enabled = true/false`）× `CompilationMode.None` / `Partial`** 共 4 组对照用例。测量块在 `startActivityAndWait` 后继续用 UiAutomator 等待首页目录条目「UI 交互」出现并 `waitForIdle()`，确保窗口覆盖 `reportFullyDrawn()`，同时产出 `timeToInitialDisplayMs`（TTID）与 `timeToFullDisplayMs`（TTFD）。
3. **ScrollBenchmark**：量化评估首页列表滚动时的帧耗时分布（`FrameTimingMetric`），对比 `CompilationMode.None` 与 `CompilationMode.Partial` 两档预编译强度，与 `StartupBenchmark` 配合定位「冷启动是否变慢」「滑动是否更卡」两类回归。

---

## 运行方式

### 真机与环境前提
- **设备要求**：本模块 `minSdk = 28`，需 **Android 9.0（API 28）及以上**真机或模拟器（Macrobenchmark 官方推荐真机，推荐 Android 12+ / API 31+ 以获得更稳定的时钟与编译模式控制）。
- **连接与调试**：通过 USB 连接电脑，设备开启「开发者选项 → USB 调试」并授权本机调试；执行前可用 `adb devices` 确认设备状态为 `device`。测试期间保持屏幕解锁、关闭省电模式，避免后台高负载任务干扰数据。
- **变体与 flavor 定向**：`:app` 含 `demo` / `prod` 两个 `contentType` flavor。本模块不声明 `productFlavors`，已在 `defaultConfig` 配置 `missingDimensionStrategy("contentType", "prod")` 定向匹配 `:app` 的 `prod` 变体，避免解析 `benchmarkRelease` 目标 APK 时出现变体二义性。
- **被测包名自动注入**：三个基准类均从插桩参数 `androidx.benchmark.targetPackageName` 读取被测包名（并做非空校验）。Baseline Profile Gradle 插件在通过 Gradle 运行测试时会按被测 APK 的 `applicationId` **自动注入**该参数（当前 `prod` 目标包名为 `com.example.william.my.application`），无需手动传入。
  - 若使用 `adb shell am instrument` 手动执行，需自行追加：`-e androidx.benchmark.targetPackageName com.example.william.my.application`。
- **构建参数约定**：
  - 统一带上 `-PenableFlutter=false`，避免本地未安装 Flutter SDK 时配置阶段失败；
  - 使用精准变体任务 `connectedBenchmarkReleaseAndroidTest`（测 `benchmarkRelease`，混淆压缩且接近发布态）或 `connectedNonMinifiedReleaseAndroidTest`（测 `nonMinifiedRelease`，不混淆压缩，常用于对照/Profile 收集），不要用笼统的 `connectedCheck`；
  - 通过 `-Pandroid.testInstrumentationRunnerArguments.class=<全限定类名>` 只跑指定测试类；省略该参数则运行该变体下全部基准测试。

### 1. 生成 Baseline Profile
```bash
# 方式 A：直接运行基准变体上的生成器测试（产物由 AGP 拉回 benchmarks/build/outputs/）
./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator

# 方式 B：一键执行 nonMinifiedRelease 生成并收集到固定目录（插件自带任务，仅 nonMinifiedRelease 提供 collect 任务）
./gradlew :benchmarks:collectNonMinifiedReleaseBaselineProfile -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.BaselineProfileGenerator
```

**Profile 产物落盘与合入路径**：
- **方式 A（`connected*AndroidTest`）**：`BaselineProfileRule.collect` 在设备端生成的 `*-baseline-prof.txt`（以及启动 Profile 规则文件）与测试结果一起由 AGP / UTP 拉回到 `benchmarks/build/outputs/` 目录下（如 `benchmarks/build/outputs/androidTest-results/connected/<variant>/` 一带及设备额外输出目录）。
- **方式 B（`collectNonMinifiedReleaseBaselineProfile`）**：插件自动运行测试并汇总规则，输出到 `benchmarks/build/intermediates/baselineprofiles/` 下的 `baseline-prof.txt`（及启动 Profile 文件）。
- **让 Release 包默认携带 Profile 的方法**：将生成的基线规则合入 `app/src/main/generated/baselineProfiles/baseline-prof.txt`（consumer 插件默认读取 `src/<variant>/generated/baselineProfiles/` 目录），或在 `app` 的 `dependencies` 中自行接线 `baselineProfile(project(":benchmarks"))` 后打包 Release。当前工程未默认声明 `baselineProfile` 依赖，也未预置 `baseline-prof.txt` 文件，按需选择上述方式合入即可。

### 2. 执行冷启动性能对比测试（门控开关 × 预编译档位）
```bash
./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.StartupBenchmark
```

### 3. 执行列表滚动帧耗时基准测试
```bash
./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -PenableFlutter=false -Pandroid.testInstrumentationRunnerArguments.class=com.example.william.my.benchmarks.ScrollBenchmark
```

### 4. 非混淆变体对照运行
将上述命令中的 `connectedBenchmarkReleaseAndroidTest` 替换为 `connectedNonMinifiedReleaseAndroidTest` 即可在 `nonMinifiedRelease` 变体上执行同名测试。

## 报告生成

基准测试结束后，`Macrobenchmark` 会把原始数据写入 `benchmarks/build/outputs/` 下的测试结果目录（如 `androidTest-results/connected/<variant>/...`）中的 `benchmarkData.json`（AGP 9 / UTP 架构下不再固定输出到旧的 `connected_check` 目录）。直接打开 JSON 难以阅读，可用 `tools/benchmark-report.py` 汇总成 Markdown 报告——脚本默认按 `**/build/outputs/**/benchmarkData.json` 递归扫描，直接运行即可自动找到结果。

### 基本用法
```bash
# 1. 按项目默认 glob 自动检索全部 benchmarkData.json（推荐，跑完基准后直接执行）
./tools/benchmark-report.py

# 2. 显式指定目录或文件（如指定某次变体结果目录）
./tools/benchmark-report.py benchmarks/build/outputs/androidTest-results
./tools/benchmark-report.py path/to/run1/benchmarkData.json path/to/run2/benchmarkData.json

# 3. 输出到文件（推荐 PR 场景，附在 CI 产物里）
./tools/benchmark-report.py -o reports/benchmark.md
```

### 报告结构
- 按 `className`（基准测试类）分组；
- 每组内按 `params`（`compilationMode`/`iterations`/`startupMode`/`targetPackage` 及自定义参数）再分小节；
- 每个基准按 `metrics` 字段展开，统计值字段优先级：`minimum → median → mean → stdDev → p50/p90/p95/p99 → maximum`；
- 顶部列出数据来源（运行目录相对项目根的路径），便于交叉对比不同设备/不同 PR 的结果。

> 脚本仅依赖 Python 3.10+ 标准库，无第三方依赖。

<!--region graph-->
```mermaid
---
config:
  layout: elk
  elk:
    nodePlacementStrategy: SIMPLE
---
graph TB
  subgraph :libs
    direction TB
    :libs:lib_eventbus[lib_eventbus]:::android-library
    :libs:lib_httpurl[lib_httpurl]:::android-library
    :libs:lib_image_loader[lib_image_loader]:::android-library
    :libs:lib_ktor[lib_ktor]:::android-library
    :libs:lib_mqtt[lib_mqtt]:::android-library
    :libs:lib_mqtt_hivemq[lib_mqtt_hivemq]:::android-library
    :libs:lib_mqtt_paho_service[lib_mqtt_paho_service]:::android-library
    :libs:lib_nanohttpd[lib_nanohttpd]:::android-library
    :libs:lib_netty[lib_netty]:::android-library
    :libs:lib_ninepatch[lib_ninepatch]:::android-library
    :libs:lib_okhttp[lib_okhttp]:::android-library
    :libs:lib_retrofit[lib_retrofit]:::android-library
    :libs:lib_retrofit_rx[lib_retrofit_rx]:::android-library
    :libs:lib_rx_download[lib_rx_download]:::android-library
    :libs:lib_rx_request[lib_rx_request]:::android-library
    :libs:lib_rx_upload[lib_rx_upload]:::android-library
    :libs:lib_sse_ktor[lib_sse_ktor]:::android-library
    :libs:lib_sse_okhttp[lib_sse_okhttp]:::android-library
    :libs:lib_volley[lib_volley]:::android-library
    :libs:lib_websocket_java[lib_websocket_java]:::android-library
    :libs:lib_websocket_okhttp[lib_websocket_okhttp]:::android-library
    :libs:lib_widget[lib_widget]:::android-library
  end
  subgraph :modules
    direction TB
    :modules:module_anim[module_anim]:::android-library
    :modules:module_arch[module_arch]:::android-library
    :modules:module_async[module_async]:::android-library
    :modules:module_bluetooth[module_bluetooth]:::android-library
    :modules:module_chart[module_chart]:::android-library
    :modules:module_component[module_component]:::android-library
    :modules:module_compose[module_compose]:::android-library
    :modules:module_database[module_database]:::android-library
    :modules:module_di[module_di]:::android-library
    :modules:module_event[module_event]:::android-library
    :modules:module_feature[module_feature]:::android-library
    :modules:module_flutter[module_flutter]:::android-library
    :modules:module_gpuimage[module_gpuimage]:::android-library
    :modules:module_graphics[module_graphics]:::android-library
    :modules:module_http[module_http]:::android-library
    :modules:module_image_loader[module_image_loader]:::android-library
    :modules:module_ipc[module_ipc]:::android-library
    :modules:module_jetpack[module_jetpack]:::android-library
    :modules:module_kotlin[module_kotlin]:::android-library
    :modules:module_markdown[module_markdown]:::android-library
    :modules:module_media[module_media]:::android-library
    :modules:module_ml[module_ml]:::android-library
    :modules:module_mqtt[module_mqtt]:::android-library
    :modules:module_performance[module_performance]:::android-library
    :modules:module_reactive[module_reactive]:::android-library
    :modules:module_sample[module_sample]:::android-library
    :modules:module_scheduler[module_scheduler]:::android-library
    :modules:module_security[module_security]:::android-library
    :modules:module_socket[module_socket]:::android-library
    :modules:module_sse[module_sse]:::android-library
    :modules:module_storage[module_storage]:::android-library
    :modules:module_system_service[module_system_service]:::android-library
    :modules:module_tab[module_tab]:::android-library
    :modules:module_widget[module_widget]:::android-library
    :modules:module_widget_custom[module_widget_custom]:::android-library
    :modules:module_widget_thirdparty[module_widget_thirdparty]:::android-library
  end
  subgraph :basic
    direction TB
    :basic:basic_database[basic_database]:::android-library
    :basic:basic_datastore[basic_datastore]:::android-library
    :basic:basic_lib[basic_lib]:::android-library
    :basic:basic_model[basic_model]:::jvm-library
    :basic:basic_network[basic_network]:::android-library
    :basic:basic_repo[basic_repo]:::android-library
    :basic:basic_server[basic_server]:::android-library
    :basic:basic_shared[basic_shared]:::android-library
    :basic:basic_sync[basic_sync]:::android-library
  end
  :flutter[flutter]:::unknown
  :benchmarks[benchmarks]:::android-test
  :app[app]:::android-application

  :app -.-> :basic:basic_database
  :app -.-> :basic:basic_datastore
  :app -.-> :basic:basic_lib
  :app -.-> :basic:basic_model
  :app -.-> :basic:basic_network
  :app -.-> :basic:basic_repo
  :app -.-> :basic:basic_shared
  :app -.-> :basic:basic_sync
  :app -.-> :modules:module_anim
  :app -.-> :modules:module_arch
  :app -.-> :modules:module_async
  :app -.-> :modules:module_bluetooth
  :app -.-> :modules:module_chart
  :app -.-> :modules:module_component
  :app -.-> :modules:module_compose
  :app -.-> :modules:module_database
  :app -.-> :modules:module_di
  :app -.-> :modules:module_event
  :app -.-> :modules:module_feature
  :app -.-> :modules:module_flutter
  :app -.-> :modules:module_gpuimage
  :app -.-> :modules:module_graphics
  :app -.-> :modules:module_http
  :app -.-> :modules:module_image_loader
  :app -.-> :modules:module_ipc
  :app -.-> :modules:module_jetpack
  :app -.-> :modules:module_kotlin
  :app -.-> :modules:module_markdown
  :app -.-> :modules:module_media
  :app -.-> :modules:module_ml
  :app -.-> :modules:module_mqtt
  :app -.-> :modules:module_performance
  :app -.-> :modules:module_reactive
  :app -.-> :modules:module_sample
  :app -.-> :modules:module_scheduler
  :app -.-> :modules:module_security
  :app -.-> :modules:module_socket
  :app -.-> :modules:module_sse
  :app -.-> :modules:module_storage
  :app -.-> :modules:module_system_service
  :app -.-> :modules:module_tab
  :app -.-> :modules:module_widget
  :app -.-> :modules:module_widget_custom
  :app -.-> :modules:module_widget_thirdparty
  :basic:basic_database -.-> :basic:basic_lib
  :basic:basic_database --> :basic:basic_model
  :basic:basic_database -.-> :basic:basic_shared
  :basic:basic_datastore -.-> :basic:basic_lib
  :basic:basic_datastore --> :basic:basic_model
  :basic:basic_datastore -.-> :basic:basic_shared
  :basic:basic_network -.-> :basic:basic_lib
  :basic:basic_network --> :basic:basic_model
  :basic:basic_network -.-> :basic:basic_shared
  :basic:basic_network --> :libs:lib_okhttp
  :basic:basic_network --> :libs:lib_retrofit
  :basic:basic_network --> :libs:lib_retrofit_rx
  :basic:basic_repo --> :basic:basic_database
  :basic:basic_repo -.-> :basic:basic_lib
  :basic:basic_repo --> :basic:basic_model
  :basic:basic_repo --> :basic:basic_network
  :basic:basic_repo -.-> :basic:basic_shared
  :basic:basic_server -.-> :basic:basic_lib
  :basic:basic_server -.-> :basic:basic_shared
  :basic:basic_server -.-> :libs:lib_nanohttpd
  :basic:basic_server -.-> :libs:lib_netty
  :basic:basic_server -.-> :libs:lib_websocket_java
  :basic:basic_shared -.-> :basic:basic_lib
  :basic:basic_sync --> :basic:basic_datastore
  :basic:basic_sync -.-> :basic:basic_lib
  :basic:basic_sync --> :basic:basic_repo
  :basic:basic_sync -.-> :basic:basic_shared
  :benchmarks -.->|testedApks| :app
  :libs:lib_mqtt_hivemq --> :libs:lib_mqtt
  :libs:lib_mqtt_paho_service --> :libs:lib_mqtt
  :libs:lib_retrofit --> :libs:lib_okhttp
  :libs:lib_retrofit_rx --> :libs:lib_retrofit
  :libs:lib_rx_download --> :libs:lib_retrofit_rx
  :libs:lib_rx_request --> :libs:lib_retrofit_rx
  :libs:lib_rx_upload --> :libs:lib_retrofit_rx
  :modules:module_anim -.-> :basic:basic_lib
  :modules:module_anim -.-> :basic:basic_shared
  :modules:module_arch -.-> :basic:basic_lib
  :modules:module_arch -.-> :basic:basic_repo
  :modules:module_arch -.-> :basic:basic_shared
  :modules:module_arch -.-> :basic:basic_sync
  :modules:module_async -.-> :basic:basic_lib
  :modules:module_async -.-> :basic:basic_shared
  :modules:module_bluetooth -.-> :basic:basic_lib
  :modules:module_bluetooth -.-> :basic:basic_shared
  :modules:module_chart -.-> :basic:basic_lib
  :modules:module_chart -.-> :basic:basic_shared
  :modules:module_component -.-> :basic:basic_lib
  :modules:module_component -.-> :basic:basic_shared
  :modules:module_compose -.-> :basic:basic_lib
  :modules:module_compose -.-> :basic:basic_shared
  :modules:module_database -.-> :basic:basic_lib
  :modules:module_database -.-> :basic:basic_shared
  :modules:module_di -.-> :basic:basic_lib
  :modules:module_di -.-> :basic:basic_shared
  :modules:module_event -.-> :basic:basic_lib
  :modules:module_event -.-> :basic:basic_shared
  :modules:module_event -.-> :libs:lib_eventbus
  :modules:module_feature -.-> :basic:basic_lib
  :modules:module_feature -.-> :basic:basic_shared
  :modules:module_flutter -.-> :basic:basic_lib
  :modules:module_flutter -.-> :basic:basic_shared
  :modules:module_flutter -.-> :flutter
  :modules:module_gpuimage -.-> :basic:basic_lib
  :modules:module_gpuimage -.-> :basic:basic_shared
  :modules:module_graphics -.-> :basic:basic_lib
  :modules:module_graphics -.-> :basic:basic_shared
  :modules:module_http -.-> :basic:basic_lib
  :modules:module_http -.-> :basic:basic_repo
  :modules:module_http -.-> :basic:basic_shared
  :modules:module_http -.-> :libs:lib_httpurl
  :modules:module_http -.-> :libs:lib_ktor
  :modules:module_http -.-> :libs:lib_okhttp
  :modules:module_http -.-> :libs:lib_retrofit
  :modules:module_http -.-> :libs:lib_retrofit_rx
  :modules:module_http -.-> :libs:lib_rx_download
  :modules:module_http -.-> :libs:lib_rx_request
  :modules:module_http -.-> :libs:lib_rx_upload
  :modules:module_http -.-> :libs:lib_volley
  :modules:module_image_loader -.-> :basic:basic_lib
  :modules:module_image_loader -.-> :basic:basic_shared
  :modules:module_image_loader -.-> :libs:lib_image_loader
  :modules:module_ipc -.-> :basic:basic_lib
  :modules:module_ipc -.-> :basic:basic_shared
  :modules:module_jetpack -.-> :basic:basic_lib
  :modules:module_jetpack -.-> :basic:basic_repo
  :modules:module_jetpack -.-> :basic:basic_shared
  :modules:module_kotlin -.-> :basic:basic_lib
  :modules:module_kotlin -.-> :basic:basic_repo
  :modules:module_kotlin -.-> :basic:basic_shared
  :modules:module_markdown -.-> :basic:basic_lib
  :modules:module_markdown -.-> :basic:basic_shared
  :modules:module_media -.-> :basic:basic_lib
  :modules:module_media -.-> :basic:basic_shared
  :modules:module_ml -.-> :basic:basic_lib
  :modules:module_ml -.-> :basic:basic_shared
  :modules:module_mqtt -.-> :basic:basic_lib
  :modules:module_mqtt -.-> :basic:basic_shared
  :modules:module_mqtt -.-> :libs:lib_mqtt
  :modules:module_mqtt -.-> :libs:lib_mqtt_hivemq
  :modules:module_mqtt -.-> :libs:lib_mqtt_paho_service
  :modules:module_performance -.-> :basic:basic_lib
  :modules:module_performance -.-> :basic:basic_shared
  :modules:module_reactive -.-> :basic:basic_lib
  :modules:module_reactive -.-> :basic:basic_shared
  :modules:module_sample -.-> :basic:basic_lib
  :modules:module_sample -.-> :basic:basic_shared
  :modules:module_scheduler -.-> :basic:basic_lib
  :modules:module_scheduler -.-> :basic:basic_shared
  :modules:module_security -.-> :basic:basic_lib
  :modules:module_security -.-> :basic:basic_shared
  :modules:module_socket -.-> :basic:basic_lib
  :modules:module_socket -.-> :basic:basic_server
  :modules:module_socket -.-> :basic:basic_shared
  :modules:module_socket -.-> :libs:lib_netty
  :modules:module_socket -.-> :libs:lib_websocket_java
  :modules:module_socket -.-> :libs:lib_websocket_okhttp
  :modules:module_sse -.-> :basic:basic_lib
  :modules:module_sse -.-> :basic:basic_shared
  :modules:module_sse -.-> :libs:lib_sse_ktor
  :modules:module_sse -.-> :libs:lib_sse_okhttp
  :modules:module_storage -.-> :basic:basic_lib
  :modules:module_storage -.-> :basic:basic_shared
  :modules:module_system_service -.-> :basic:basic_lib
  :modules:module_system_service -.-> :basic:basic_shared
  :modules:module_tab -.-> :basic:basic_lib
  :modules:module_tab -.-> :basic:basic_shared
  :modules:module_widget -.-> :basic:basic_lib
  :modules:module_widget -.-> :basic:basic_shared
  :modules:module_widget -.-> :libs:lib_widget
  :modules:module_widget_custom -.-> :basic:basic_lib
  :modules:module_widget_custom -.-> :basic:basic_shared
  :modules:module_widget_custom -.-> :libs:lib_ninepatch
  :modules:module_widget_custom -.-> :libs:lib_widget
  :modules:module_widget_thirdparty -.-> :basic:basic_lib
  :modules:module_widget_thirdparty -.-> :basic:basic_shared

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef android-test fill:#A0C4FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

<details><summary>📋 Graph legend</summary>

```mermaid
graph TB
  application[application]:::android-application
  feature[feature]:::android-feature
  library[library]:::android-library
  jvm[jvm]:::jvm-library

  application -.-> feature
  library --> jvm

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef android-test fill:#A0C4FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

</details>
<!--endregion-->
