# 本次 COUI 2.3.0 开发验证记录

- Java 语法解析：60 个源文件，0 错误。
- 项目静态检查：6 个竖屏 Activity、10 个 Kotlin 源文件、XML、R8 配置、COUI 依赖及接入点、构建工作流通过。
- 原播放手势及定位：42 项通过。
- 原材质与几何策略：95 项通过。
- COUI 2.3.0 色彩、字号、控件几何、回退参数：39 项通过。
- 底栏捕获尺寸与限频：59 项通过。
- 合计 235 项 JVM 断言通过。上述检查不代替 Kotlin/Android 类型编译。
- 本地 Gradle Wrapper 尝试获取 9.6.1，因网络不可达失败。环境没有 Android SDK / 模拟器；实际 APK、R8 输出、真机材质表现和性能尚未验证。
- 原网络、model、util 文件逐个与上传 NLdy zip 比对，内容不变。
- GitHub Actions 请先手动 Run workflow；只有编译、单测、签名和 R8 mapping 全部成功后再做真机验收和正式发行。

提交描述：refactor(ui): 接入 COUI 2.3.0 悬浮导航及材质主题，统一控件视觉并保留原有业务和 R8 Full 发布流程。


## GitHub Actions #8 构建修复

用户提供的日志显示 SDK 许可证已接受，但安装阶段报 `Failed to find package 'platforms;android-37'`，编译步骤未执行。已将 workflow 安装及检测路径改为 Android SDK Platform 37.0（`platforms;android-37.0`），在 sdkmanager 使用 `--channel=3`，Gradle 显式声明 release(37)、minorApiLevel=0，并明确对齐 KGP 与 COUI 的 Kotlin 2.4.10。保留版本、业务源码和 R8 Full。实际 Android SDK 下载/完整 APK 编译仍需 Actions 验证。

本轮额外模拟验证通过 8 项：SDK 已安装、两项缺失、仅平台缺失、仅 Build Tools 缺失、许可证失败、安装失败、本地 SDK 缺失和本地 Build Tools 缺失。235 项原 JVM 断言及静态检查复跑通过。模拟验证不代表真实 SDK 下载或安卓编译成功。


## GitHub Actions #9 构建修复

日志确认 Android SDK 37.0、Gradle 9.6.1 和项目静态检查已成功。构建在 Gradle 任务选择阶段终止：`Task 'testReleaseUnitTest' not found in root project 'NLdy'`。AGP 9 默认仅为 tested build type 创建 JVM 单元测试组件；本项目需要 Release 单元测试，因此显式设置 `android.onlyEnableUnitTestForTheTestedBuildType=false`。依据 Android 官方 AGP 9.0 发行说明：https://developer.android.com/build/releases/agp-9-0-0-release-notes 。

保留原 `clean testReleaseUnitTest assembleRelease` 命令、签名/对齐检查、R8 Full、COUI 2.3.0 及所有原源码。静态检查增加对应配置与真实测试门禁断言。当前环境仍不具备 Android SDK 和可下载 Gradle 依赖的网络条件，未运行实际的 AGP 任务或生成 APK。下一次 Actions 应验证 Release 测试任务、编译与 R8。

本轮复跑：60 个 Java 源文件语法检查、项目静态检查和原 235 项 JVM 断言全部通过。这里只验证源码及测试门禁配置，实际 Gradle Release 单元测试仍待 CI。


## GitHub Actions #10 构建修复

日志确认 SDK、Gradle、Release 测试任务选择问题已排除，构建进入 Kotlin 编译与 Manifest 合并。失败原因是官方 `coui-blur-android:2.3.0` AAR 的 minSdk=33，无法安装在原 NLdy minSdk=23 的 APK 中。用户提供的 COUI 2.3.0 源码 `coui-blur/build.gradle.kts` 也明确声明 minSdk=33，其他 COUI 基础模块依然以 23 为最低版本。

使用 Android 官方 Product Flavors 方案，保留同一包名、签名、版本、业务和 UI 组件，分离材质提供器：full (33+) 依赖官方 blur AAR；compat (23+) 不打包该 AAR、不创建 DockGlassBackdrop，保留原库 fallback。未使用 tools:overrideLibrary。两个 APK 均运行独立 Release JVM 单测、R8 Full、压缩、APK minSdk/包名/签名/对齐和 mapping 验证；GitHub Actions 正式发布两个 APK。

Kotlin getOpacity 弃用警告不构成本次失败，暂保留现有 Drawable 实现。当前环境仍不能下载 Gradle 依赖/Android SDK，无法完成真正的双变体编译或真机验收。
