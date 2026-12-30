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
