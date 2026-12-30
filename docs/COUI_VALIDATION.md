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
