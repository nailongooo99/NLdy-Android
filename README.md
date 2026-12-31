# NLdy

NLdy 是基于 Kotlin / Jetpack Compose 与 AndroidX Media3（保留既有 Java 播放与业务内核） 的第三方抖音客户端，面向手机竖屏触控体验。原 TV 版的播放、推荐、直播、关注、搜索、个人资料和多账号逻辑在此基础上适配；不再提供 TV 启动入口、遥控器快捷键、局域网遥控/投屏中转服务或云端应用更新检测。

软件代码由 ChatGPT 辅助生成。

## 必看提示词（后续开发请原样使用）

请严格按照我的要求进行生成/修复，软件的所有ui等设计风格/语言都必须参考我给你上传的coui-2.3.0.zip文件中的样式为准，禁止使用其他设计语言！启用经过 R8 Full 优化的 Release 发布版本！如有疑问请先提出，如无疑问，请将优化后的最终完整项目文件zip打包发我，其他地方别动，禁止修改其他任何代码！注意细节部分处理。所写代码注并且我要提交git，请给我一句话概括git提交时的描述。注意必须要满足先前所有对话的逻辑要求。自己先测试一下代码是否正确运行，有没有逻辑漏洞等问题。注意适配所有品牌不同设备系统限制等。我是一个小白，请完整、详细的帮助我完成开发！

## 2.0.7 优化说明

- 推荐与独立播放页的底部常驻控制独立于临时提示状态：切集、预热、暂停/恢复、控件超时、面板关闭分别处理；清屏仍保留精简控制。
- 工具条按 Awe 1.1.2 的 `ToolStrip` / `WatchTools` 上展交互重新组织，保留既有 14 个操作；只参考交互，不复制其 SwiftUI 代码或视觉风格。
- 左右长按固定 2×，上滑锁定，下滑解锁；无方向松手保留既有锁定，未锁定时恢复设置速度。取消与多指事件不提交锁定。
- 「我的」分区使用 COUI 原版 `ChipTabRow`；关注、搜索、我的采用固定标题渐进模糊顶栏；播放胶囊和工具面板接入 COUI 原版底栏和弹窗材质预设。
- 新增网格宽度、持久化列数以及手势/控件显示的 JVM 回归测试。测试边界详见 [2.0.7 验证记录](docs/RELEASE_2.0.7.md)。

## 本次 COUI 2.3.0 UI 一致性完善

- 保留原项目版本号 2.0.7 / 2007、包名、账户数据格式、接口、播放器逻辑和原 GitHub Actions 签名发行方案。
- 统一旧 View 的 COUI 语义色、字号/行高、按钮按压/禁用/聚焦、搜索/验证码/弹窗输入框、原生框架深浅主题、卡片与弹窗轮廓。
- 常用图标直接使用上传库的单色矢量路径；上游没有匹配图形的业务图标保持原语义。
- 完整材质版增加直播控制组以及评论详情面板的上游 COUI 背景接入；旧设备及后台无法安全捕获时使用原库实色语义回退，不再伪造渐变玻璃边缘。
- 扩展 JVM token 测试和 CI 静态材质接线检查。实际验证范围见 [本次 UI 验证记录](docs/COUI_UI_AUDIT.md)。当前工作环境缺少 Android SDK，不能声称 APK 已编译、R8 已执行或真机已验收。

## UI 重构（COUI 2.3.0）

本次以用户上传的 COUI 2.3.0 源码为唯一视觉规范，直接集成上游 Apache-2.0 库（COUI UI、icons、preference；完整材质版额外集成 blur）。五项悬浮导航采用真实 `FloatingNavigationBar` / `FloatingNavigationBarItem`，使用原版 56dp 胶囊、图标、触摸动效、边缘光影与材质混合；不再使用 Glasmio 自绘选中透镜。保持推荐视频播放时隐藏底栏及原有频道切换逻辑。

Java 页面沿用原有业务视图与回调，统一通过 `CouiTokens.java`、`Ui.java`、COUI squircle 原库轮廓和原生材质适配器使用 COUI 深浅色、字号、控件几何。播放 Compose 控件接入 COUI Theme、Text、IconButton。视频画面、原品牌、登录、网络、账户及 Media3 内核不变。旧 View 的按钮、输入、弹窗等不是全部原库 Compose 控件，不能承诺整应用逐像素一致或全部材质无降级。

完整材质版在 API 33 以上使用 COUI 的 `layerBackdrop` 与 `couiViewBlur` 实现原库底栏及播放胶囊材质，使用 `progressiveTextureBlur` 实现浏览页顶栏渐进模糊、`couiMaterialBlur` 实现工具面板材质；硬件画面不可捕获时使用 COUI 的实色回退。兼容版不打包仅支持 API 33+ 的 blur AAR，使用同一原库悬浮栏及其无背景模糊回退，不启动背景采样。页面取样限频且只在可见时进行，旧设备兼容保留。详见 [COUI 设计与验证说明](docs/COUI_DESIGN_CONTRACT.md)。

## 手机端使用

- 打开应用后选择账号或扫码登录，首次登录也可以游客体验推荐流。原有扫码认证协议不变，需要另一台设备扫描登录二维码。
- 非推荐播放页面底部提供直播、关注、推荐、搜索、我的五项导航；推荐播放时自动收起应用导航，点击「工具 → 切换频道」可直接切换，独立视频页工具可返回上一页。
- 推荐流及从历史、搜索、收藏、作者主页进入的视频使用相同播放控件：底部作者、时间、点赞组合胶囊，右侧仅保留工具与详情入口。
- 上下滑动切换视频，单击空白画面暂停/继续（单击等待系统双击超时），双击视频点赞。
- 播放中长按左右四分之一区域临时 2×，松手恢复原速度；长按后向上滑并松手锁定当前播放流的 2×，再次长按任意一侧向下滑并松手解除锁定（恢复设置中的倍速），也可通过倍速选择解除锁定；暂停时长按不强制起播。
- 横向拖动底部胶囊按相对位置定位（按下不跳转），显示目标时间，松手才提交；取消、多指干扰不跳转，保留原播放/暂停状态。未就绪、无时长或不可定位的媒体不跳转。
- 点击胶囊作者文字或详情按钮，或在胶囊内明显向上滑打开作品详情和评论；详情打开时调整视频可视区域并保持当前视频，不自动切换下一条。关闭后恢复原区域。窄屏采用底部面板，宽窗口采用侧面板。
- 双指张开进入清屏，保留紧凑退出、时间、暂停及倍速控制；双指缩合或系统返回恢复，清屏状态在同一流切集时保留。
- 工具菜单从右下角「工具」按钮向上弹出，点击外部或关闭按钮收起，列表可滚动。菜单包含播放设置、画面旋转、从头播放、点赞、收藏、作者、关注、分享、频道/返回、详情、清屏、倍速、快进与快退。作者头像可直接打开个人主页。
- 视频状态栏透明，保留时间、电量和系统手势；导航栏随视频取色，无法取样时回退封面/黑色。没有新增系统权限。
- 直播上下滑动切换房间，点画面显示暂停、关注、指定房间及设置等触控入口；失败时可点击重试。
- 我的 → 设置 → 视频排版可分别设置主页/关注、搜索结果、我的视频及作者主页的每行 2–5 列，默认全部 3 列。极窄窗口会安全降列。推荐沉浸式单视频播放不改成网格。
- 搜索页支持手机键盘输入和历史关键词横向滑动；我的页面支持账号管理、历史、收藏和原播放设置。
- 长按已保存的账号卡片可以移除账号；分享视频调用 Android 系统分享面板。
- 使用 Android 系统返回键/返回手势返回上一级，不依赖遥控器。
- 关于页面仅显示本地安装版本，不连接更新服务器；新版本从 GitHub Releases 手动安装。

## 环境与兼容性

- 同一项目、同一签名、包名与版本，构建两个 R8 Full Release APK；compileSdk 37.0、targetSdk 34 保持不变。
  - **`NLdy-2.0.7.apk`**：完整材质版（Android 13 / API 33 及以上）。
  - **`NLdy-2.0.7-compat.apk`**：兼容版（Android 6.0 / API 23 及以上），不含 COUI blur AAR。Android 6–12 请下载此版本；新设备优先完整材质版。
- Java/Kotlin 源码、COUI 2.3.0（Compose 1.11.1、Kotlin 2.4.10），构建工具与上传参考项目对齐：JDK 21、Gradle 9.6.1、AGP 9.3.1、Android Build Tools 37.0.0。
- 使用原生屏幕密度与系统字体比例、状态栏及导航栏，不再强制横屏或修改设备密度。支持常规全面屏和系统软键盘。
- 保留原应用 ID `ink.pengfei.douyin`、本地配置及账号数据存储结构。本次升级至 `2.0.7` / versionCode 2007。若发布新版本请同步更新 `build.gradle` 与 `build.sh` 的默认版本值、或设置对应环境变量。
- 只有使用相同应用 ID、相同签名密钥且版本号允许时才能覆盖安装并保留原数据。不同签名无法直接替换。
- 不承诺不同系统品牌、设备解码器、第三方网络接口和所有权限限制在未经真机验证时完全一致。

## GitHub Actions 自动构建

工程包含 `.github/workflows/release.yml`，不需要使用 Android Studio 才能在 GitHub 构建。解压后将 **NLdy 目录里面的全部文件** 提交到仓库根目录（包括隐藏的 `.github` 目录）。

### 先在 Actions 测试构建（推荐）

1. 在 GitHub 仓库的 **Actions** 页面选择 **NLdy Release**。
2. 点击 **Run workflow**。工作流会安装 JDK、SDK、Gradle，执行静态检查、既有播放与材质 JVM 回归测试、底栏采样策略及网格布局 JVM 回归测试、Kotlin 手势策略 JUnit 测试并分别构建两个 Release APK。
3. 构建成功后，在该次运行页面的 Artifacts 下载 `NLdy-release-apk`；内含完整材质版和兼容版 APK，同时可下载两份用于排查混淆崩溃的 `NLdy-release-mapping`。
4. 无发布签名时，手动测试构建使用 Android 调试签名（仍然是非 debug、已开启 R8 Full 的 Release 构建），只供测试，不应拿去正式发行。每次使用临时密钥可能导致无法覆盖安装。

### 正式发行（需要固定签名）

正式发行必须使用长期保存的签名文件。若你已有旧版签名，优先使用它，不要随意创建新的签名。

如果没有旧密钥，首次建立时可使用 JDK 的 keytool（务必自行保存密钥和密码）：

```sh
keytool -genkeypair -v -keystore nldy-release.jks -alias nldy -keyalg RSA -keysize 2048 -validity 10000
```

将 JKS 编码为 Base64（Linux/macOS）：

```sh
base64 < nldy-release.jks | tr -d '\n'
```

在 GitHub 仓库 **Settings → Secrets and variables → Actions → New repository secret** 创建四个 Secret：

| Secret | 值 |
|---|---|
| NLDY_KEYSTORE_BASE64 | JKS 签名文件 Base64 内容 |
| NLDY_STORE_PASSWORD | 密钥库密码 |
| NLDY_KEY_ALIAS | 密钥别名，例如 nldy |
| NLDY_KEY_PASSWORD | 密钥密码 |

请勿提交 JKS、原始密码或 Base64 到仓库。先确认分支代码已提交并推送，再创建与版本号一致且尚未使用的标签：

```sh
git tag v2.0.7
git push origin v2.0.7
```

标签触发工作流，构建成功、签名校验通过且标签版本匹配后，自动将 `NLdy-2.0.7.apk` 和 `NLdy-2.0.7-compat.apk` 一并上传至 GitHub Release。正式发行缺少签名 Secrets 时会直接失败，不会用临时测试密钥发布。

## 本地构建（可选）

安装 JDK 21、Android SDK Platform 37.0 / Build Tools 37.0.0，设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`，可使用工程附带 Gradle Wrapper。

API 37 的 SDK 包名必须包含小版本号，避免 Actions 报 `Failed to find package 'platforms;android-37'`：

```sh
sdkmanager --channel=3 --licenses
sdkmanager --channel=3 --install "platforms;android-37.0" "build-tools;37.0.0"
```

```sh
python3 tools/check_project.py
java tools/ParseJava.java src
sh tools/test_playback_gestures.sh
sh tools/test_glass_policy.sh
sh tools/test_coui_tokens.sh
sh tools/test_dock_capture.sh
sh build.sh
```

AGP 9 默认仅生成已测试构建类型（通常为 debug）的单元测试组件。本项目在 `gradle.properties` 中显式设置 `android.onlyEnableUnitTestForTheTestedBuildType=false`，保留真正的 `testFullReleaseUnitTest` 与 `testCompatReleaseUnitTest` 任务；任一失败时禁止发行，不改用空任务或跳过测试。

产物：`build/distributions/NLdy-2.0.7.apk`（完整材质）及 `build/distributions/NLdy-2.0.7-compat.apk`（兼容）。R8 映射分别保存在 `build/outputs/mapping/fullRelease/mapping.txt` 和 `build/outputs/mapping/compatRelease/mapping.txt`。构建脚本核验每个 APK 的实际 minSdk、应用包名、签名和对齐。

正式签名的本地构建请先设置环境变量 `NLDY_KEYSTORE`（JKS 完整路径）、`NLDY_STORE_PASSWORD`、`NLDY_KEY_ALIAS`、`NLDY_KEY_PASSWORD` 和 `NLDY_REQUIRE_RELEASE_SIGNING=true`，然后执行同一个脚本。所有环境变量只能在可信环境中设置。

Release 启用 `android.enableR8.fullMode=true`、`minifyEnabled true`、`shrinkResources true`，并使用默认优化规则、Media3 库随附规则以及项目补充规则。CI 构建检查 R8 mapping 文件存在，并执行 APK 签名与对齐校验。

## 验证说明

本次验证范围见 [测试清单](docs/TESTING.md)。执行 Java 源码语法解析、资源/R8/依赖静态检查、原播放手势与材质策略回归，以及新增 COUI token 和采样策略 JVM 检查。当前工作环境缺少 Android SDK、可用 Gradle/Kotlin 依赖和模拟器，未能完成 Kotlin/Android 类型编译、Release APK/R8 构建与真机像素/性能验证；请先手动运行 GitHub Actions，再进行真机验收。未生成已验证 APK。

诊断日志沿用原内部路径和标签，参见 [调试指南](docs/DEBUG.md)。

## 致谢

感谢以下社区贡献者与开源项目对 **NLdy 2.0** 的直接贡献与启发：

- **[@benjamin1108](https://github.com/benjamin1108)**（[PR #11](https://github.com/Amor5207/douyin-tv/pull/11)）：贡献了 YouTube TV 风格冷启动选号与多账号免密切换、TicketGuard 认证推荐流、云端历史去重、原生 HUD 交互与播放进度记忆等核心思路与实现。
- **[@clxiny](https://github.com/clxiny)**（[PR #9](https://github.com/Amor5207/douyin-tv/pull/9)）：贡献了关注博主与指定直播间直达播放功能，以及窗口自适应缩放修复。
- **[@ForthgoerGa](https://github.com/ForthgoerGa)**（[PR #5](https://github.com/Amor5207/douyin-tv/pull/5) / [PR #6](https://github.com/Amor5207/douyin-tv/pull/6) / [PR #7](https://github.com/Amor5207/douyin-tv/pull/7)）：贡献了 HEVC/4K 硬件解码、SurfaceView 播放优化、原搜索基础框架、推荐流持久化去重与签名观看历史上报。
- **[COUI 2.3.0](https://github.com/suqi8/coui)**（Apache-2.0）：唯一视觉参考与实际集成的 Compose 库，许可证见 third_party/coui；旧版本参考素材的许可证仍保留。
- **[AndroidX Media3 (ExoPlayer)](https://github.com/androidx/media)**：提供稳定高效的视频与直播流硬件解码播放内核。
- **[ZXing](https://github.com/zxing/zxing)**：提供本地轻量二维码生成能力（扫码登录）。

---

## 使用声明

本项目仅供个人学习与研究使用，与抖音及其关联公司无关，未获其任何授权或背书。项目本身不提供、不存储、不分发任何视频或直播内容，所有媒体资源与内容版权归原权利人所有。登录凭证仅保存在使用者本地设备，可随时退出或清除。

## 开源协议

本项目采用 [GNU General Public License v3.0](LICENSE) 开源协议。
