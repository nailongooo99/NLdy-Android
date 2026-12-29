# NLdy

NLdy 是基于 Kotlin / Jetpack Compose 与 AndroidX Media3（保留既有 Java 播放与业务内核） 的第三方抖音客户端，面向手机竖屏触控体验。原 TV 版的播放、推荐、直播、关注、搜索、个人资料和多账号逻辑在此基础上适配；不再提供 TV 启动入口、遥控器快捷键、局域网遥控/投屏中转服务或云端应用更新检测。

软件代码由 ChatGPT 辅助生成。

## 必看提示词（后续开发请原样使用）

请严格按照我的要求进行生成/修复，软件的所有ui等设计风格/语言都必须参考我给你上传的Glasmio-main.zip文件中的样式为准，禁止使用其他设计语言！启用经过 R8 Full 优化的 Release 发布版本！如有疑问请先提出，如无疑问，请将优化后的最终完整项目文件zip打包发我，其他地方别动，禁止修改其他任何代码！注意细节部分处理。所写代码注并且我要提交git，请给我一句话概括git提交时的描述。注意必须要满足先前所有对话的逻辑要求。自己先测试一下代码是否正确运行，有没有逻辑漏洞等问题。注意适配所有品牌不同设备系统限制等。我是一个小白，请完整、详细的帮助我完成开发！

## UI 重构（Glasmio 参考）

本次采用真正的 Kotlin + Jetpack Compose 渐进式迁移：播放控件、导航胶囊、详情头部与工具页使用 Compose，玻璃 Drawable 和播放氛围层由 Kotlin 实现。深浅色、胶囊几何、光边与层次仍以用户提供的 Glasmio 源码为材质依据，采用 NLdy 自有图标与颜色，不引入 Material 主题。Awe 提供内容优先、组合式播放控件与手势组织的功能参考，不复制其专有视觉素材。原有 Java Media3 播放、网络、账户及尚未迁移的浏览页面继续使用；这不是全工程纯 Kotlin，也不是 Glasmio 光学引擎的逐像素移植。详情见 [迁移说明](docs/COMPOSE_MIGRATION.md)。

## 唯一 UI 设计规范（必须遵守）

全应用自定义界面以用户提供的 Glasmio-main.zip 为唯一视觉规范，不引入 Material、其他厂商主题、其他应用的视觉皮肤或第三方视觉设计语言。Awe 仅作为视频功能布局、操作顺序和交互逻辑的参考；无权覆盖 Glasmio 的材质、形状、颜色、文字或动画规范。

使用 `GlasmioTokens.java` 维护从原源码提取的语义角色、默认字号、间距与连续圆角规格，Java View 和 Kotlin/Compose 共享它；`GlassMaterial.kt`、`GlasmioSolidDrawable.kt` 统一材质/轮廓，加载指示器按 Glasmio 参考的 8 辐条、125ms 步进绘制。系统键盘、权限提示、系统分享与系统导航由 Android 自身负责，不属于应用可替换的自绘界面。保持原品牌图标和用户媒体内容。

原项目最低 API 23，不强制引入需要较新 SDK/NDK/Compose 的完整 Glasmio 原生光学引擎。旧设备使用源码语义参数和文档最大亮度变换的采样玻璃适配，非原生折射的逐像素复刻；未进行像素级真机对照。详细规范及页面检查见 [唯一视觉规范](docs/GLASMIO_DESIGN_CONTRACT.md)。

### 悬浮底栏玻璃修复

五项导航的胶囊不再绘制在不透明底条上。当前页面延伸到底栏背后，滚动时按照胶囊在窗口中的实际位置取样页面，经过局部模糊、Glasmio 常规玻璃色彩变换、边缘曲面坐标位移后绘制；选中透镜在同一背景上局部放大，图标与文字保持清晰，透镜沿原有弹簧动画移动。列表底部保留安全滚动空间，直播控制层也避开底栏。直播中仅低频取样当前可用的 TextureView；推荐视频隐藏底栏的原逻辑不变。旧设备、低内存设备及硬件画面暂不可取样的情形采用限频或透明材质回退。此为保留 API 23 的可移植光学适配，不是原生 Glasmio GPU 引擎逐像素移植。详见 [底栏专项说明](docs/DOCK_GLASS_FIX.md)。

## 手机端使用

- 打开应用后选择账号或扫码登录，首次登录也可以游客体验推荐流。原有扫码认证协议不变，需要另一台设备扫描登录二维码。
- 非推荐播放页面底部提供直播、关注、推荐、搜索、我的五项导航；推荐播放时自动收起应用导航，点击「工具 → 切换频道」可直接切换，独立视频页工具可返回上一页。
- 推荐流及从历史、搜索、收藏、作者主页进入的视频使用相同播放控件：底部作者、时间、点赞组合胶囊，右侧仅保留工具与详情入口。
- 上下滑动切换视频，单击空白画面暂停/继续（单击等待系统双击超时），双击视频点赞。
- 播放中长按左右四分之一区域临时 2×，松手恢复原速度；长按后向上滑并松手锁定当前播放流的 2×，通过倍速选择解除锁定；暂停时长按不强制起播。
- 横向拖动底部胶囊按相对位置定位（按下不跳转），显示目标时间，松手才提交；取消、多指干扰不跳转，保留原播放/暂停状态。未就绪、无时长或不可定位的媒体不跳转。
- 点击胶囊作者文字或详情按钮，或在胶囊内明显向上滑打开作品详情和评论；详情打开时调整视频可视区域并保持当前视频，不自动切换下一条。关闭后恢复原区域。窄屏采用底部面板，宽窗口采用侧面板。
- 双指张开进入清屏，保留紧凑退出、时间、暂停及倍速控制；双指缩合或系统返回恢复，清屏状态在同一流切集时保留。
- 工具菜单包含播放设置、画面旋转、从头播放、点赞、收藏、作者、关注、分享、频道/返回、详情、清屏、倍速、快进与快退。作者头像可直接打开个人主页。
- 视频状态栏透明，保留时间、电量和系统手势；导航栏随视频取色，无法取样时回退封面/黑色。没有新增系统权限。
- 直播上下滑动切换房间，点画面显示暂停、关注、指定房间及设置等触控入口；失败时可点击重试。
- 搜索页支持手机键盘输入和历史关键词横向滑动；我的页面支持账号管理、历史、收藏和原播放设置。
- 长按已保存的账号卡片可以移除账号；分享视频调用 Android 系统分享面板。
- 使用 Android 系统返回键/返回手势返回上一级，不依赖遥控器。
- 关于页面仅显示本地安装版本，不连接更新服务器；新版本从 GitHub Releases 手动安装。

## 环境与兼容性

- Android 6.0（API 23）及以上，compileSdk 35、targetSdk 34。
- Java 8 / Kotlin JVM 1.8 源码，Kotlin 2.0.21、Compose 1.7.6，构建使用 JDK 17、Gradle 8.9、Android Gradle Plugin 8.7.3、Android Build Tools 35.0.0。
- 使用原生屏幕密度与系统字体比例、状态栏及导航栏，不再强制横屏或修改设备密度。支持常规全面屏和系统软键盘。
- 保留原应用 ID `ink.pengfei.douyin`、本地配置及账号数据存储结构。原版本号 `2.0.6` / versionCode 2006 保持不变。若发布新版本请同步更新 `build.gradle` 与 `build.sh` 的默认版本值、或设置对应环境变量。
- 只有使用相同应用 ID、相同签名密钥且版本号允许时才能覆盖安装并保留原数据。不同签名无法直接替换。
- 不承诺不同系统品牌、设备解码器、第三方网络接口和所有权限限制在未经真机验证时完全一致。

## GitHub Actions 自动构建

工程包含 `.github/workflows/release.yml`，不需要使用 Android Studio 才能在 GitHub 构建。解压后将 **NLdy 目录里面的全部文件** 提交到仓库根目录（包括隐藏的 `.github` 目录）。

### 先在 Actions 测试构建（推荐）

1. 在 GitHub 仓库的 **Actions** 页面选择 **NLdy Release**。
2. 点击 **Run workflow**。工作流会安装 JDK、SDK、Gradle，执行静态检查、既有播放与材质 JVM 回归测试、底栏光学 JVM 回归测试、Kotlin 手势策略 JUnit 测试并构建 Release APK。
3. 构建成功后，在该次运行页面的 Artifacts 下载 `NLdy-release-apk`；内含 APK，同时可下载用于排查混淆崩溃的 `NLdy-release-mapping`。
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
git tag v2.0.6
git push origin v2.0.6
```

标签触发工作流，构建成功、签名校验通过且标签版本匹配后，自动将 `NLdy-2.0.6.apk` 上传至 GitHub Release。正式发行缺少签名 Secrets 时会直接失败，不会用临时测试密钥发布。

## 本地构建（可选）

安装 JDK 17、Gradle 8.9 和 Android SDK Platform 35 / Build Tools 35.0.0，设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`，确保 `gradle` 可在终端执行。

```sh
python3 tools/check_project.py
java tools/ParseJava.java src
sh tools/test_playback_gestures.sh
sh tools/test_glass_policy.sh
sh tools/test_glasmio_tokens.sh
sh tools/test_dock_glass.sh
sh build.sh
```

产物：`build/distributions/NLdy-2.0.6.apk`；R8 映射：`build/outputs/mapping/release/mapping.txt`。

正式签名的本地构建请先设置环境变量 `NLDY_KEYSTORE`（JKS 完整路径）、`NLDY_STORE_PASSWORD`、`NLDY_KEY_ALIAS`、`NLDY_KEY_PASSWORD` 和 `NLDY_REQUIRE_RELEASE_SIGNING=true`，然后执行同一个脚本。所有环境变量只能在可信环境中设置。

Release 启用 `android.enableR8.fullMode=true`、`minifyEnabled true`、`shrinkResources true`，并使用默认优化规则、Media3 库随附规则以及项目补充规则。CI 构建检查 R8 mapping 文件存在，并执行 APK 签名与对齐校验。

## 验证说明

本次底栏修复已通过 60 个 Java 文件的 Java 8 语法解析、10 个 Kotlin 文件及接入点静态检查、清单与资源 XML/R8 配置校验、42 项原播放手势与定位回归、95 项材质计算回归、44 项 Glasmio 视觉角色与采样回退检查以及新增的 225 项底栏模糊、折射、滚动态采样、对比度和边界回归。新增的 Kotlin 播放控件手势、倍速锁定、布局边界 JUnit 测试已经加入 testReleaseUnitTest。当前工作环境没有 Gradle 8.9、Android SDK、Kotlin 编译器及模拟器，因此尚未执行 Kotlin/Compose 类型编译、该 JUnit 测试或 R8 Release 实际构建，未生成已验证 APK。请首先手动运行 GitHub Actions，再按 [测试清单](docs/TESTING.md) 真机验证。

诊断日志沿用原内部路径和标签，参见 [调试指南](docs/DEBUG.md)。

## 致谢

感谢以下社区贡献者与开源项目对 **NLdy 2.0** 的直接贡献与启发：

- **[@benjamin1108](https://github.com/benjamin1108)**（[PR #11](https://github.com/Amor5207/douyin-tv/pull/11)）：贡献了 YouTube TV 风格冷启动选号与多账号免密切换、TicketGuard 认证推荐流、云端历史去重、原生 HUD 交互与播放进度记忆等核心思路与实现。
- **[@clxiny](https://github.com/clxiny)**（[PR #9](https://github.com/Amor5207/douyin-tv/pull/9)）：贡献了关注博主与指定直播间直达播放功能，以及窗口自适应缩放修复。
- **[@ForthgoerGa](https://github.com/ForthgoerGa)**（[PR #5](https://github.com/Amor5207/douyin-tv/pull/5) / [PR #6](https://github.com/Amor5207/douyin-tv/pull/6) / [PR #7](https://github.com/Amor5207/douyin-tv/pull/7)）：贡献了 HEVC/4K 硬件解码、SurfaceView 播放优化、原搜索基础框架、推荐流持久化去重与签名观看历史上报。
- **Glasmio**（NEORUAA，Apache-2.0）：用户提供的视觉规范、设计参考与材质角色；本项目使用独立 Kotlin / Compose 实现，不打包 Glasmio 的 Compose 库或 Apple 参考素材。
- **[AndroidX Media3 (ExoPlayer)](https://github.com/androidx/media)**：提供稳定高效的视频与直播流硬件解码播放内核。
- **[ZXing](https://github.com/zxing/zxing)**：提供本地轻量二维码生成能力（扫码登录）。

---

## 使用声明

本项目仅供个人学习与研究使用，与抖音及其关联公司无关，未获其任何授权或背书。项目本身不提供、不存储、不分发任何视频或直播内容，所有媒体资源与内容版权归原权利人所有。登录凭证仅保存在使用者本地设备，可随时退出或清除。

## 开源协议

本项目采用 [GNU General Public License v3.0](LICENSE) 开源协议。
