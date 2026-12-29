# NLdy

NLdy 是基于原生 Android Java 与 AndroidX Media3 的第三方抖音客户端，面向手机竖屏触控体验。原 TV 版的播放、推荐、直播、关注、搜索、个人资料和多账号逻辑在此基础上适配；不再提供 TV 启动入口、遥控器快捷键、局域网遥控/投屏中转服务或云端应用更新检测。

软件代码由 ChatGPT 辅助生成。

## 必看提示词（后续开发请原样使用）

请严格按照我的要求进行生成/修复，软件的所有ui等设计风格/语言都必须参考我给你上传的Glasmio-main.zip文件中的样式为准，禁止使用其他设计语言！启用经过 R8 Full 优化的 Release 发布版本！如有疑问请先提出，如无疑问，请将优化后的最终完整项目文件zip打包发我，其他地方别动，禁止修改其他任何代码！注意细节部分处理。所写代码注并且我要提交git，请给我一句话概括git提交时的描述。注意必须要满足先前所有对话的逻辑要求。自己先测试一下代码是否正确运行，有没有逻辑漏洞等问题。注意适配所有品牌不同设备系统限制等。我是一个小白，请完整、详细的帮助我完成开发！

## UI 重构（Glasmio 参考）

NLdy 保持原生 Java View 架构，统一深浅色、语义色、弹性控件、导航、分组内容、视频交互和 Sheet 几何，设计参数以用户提供的 Glasmio 源码为依据。玻璃表面由 NLdy 自有 `GlassMaterial` 实现；视频玻璃复用原低频帧取色并采用极小的预滤波采样，不依赖 Compose、AGSL、私有接口或额外权限。因原项目最低支持 API 23，此实现不是 Glasmio Compose 光学引擎的逐像素移植，无法保证与其真实折射完全一致。详细依据、限制和验证报告见 [玻璃 UI 设计说明](docs/GLASS_UI.md)。

## 手机端使用

- 打开应用后选择账号或扫码登录，首次登录也可以游客体验推荐流。原有扫码认证协议不变，需要另一台设备扫描登录二维码。
- 底部依次提供直播、关注、推荐、搜索、我的五个常驻入口，统一悬浮胶囊及选中透镜；保留系统导航边距。
- 推荐流及从历史、搜索、收藏和作者主页进入的视频播放页：上下滑动切换视频，单击空白画面暂停/继续（为区分双击点赞，单击等待系统双击超时确认），双击视频仍然点赞。
- 播放中长按画面左侧或右侧约四分之一区域的空白处临时 2× 播放，松手或手势取消恢复原先在播放设置中选择的倍速；控件区域优先响应原有操作，暂停时长按不会强制起播。
- 拖动底部带圆形滑块的内缩进度条（实际触控区域 36dp），显示目标时间，松手跳到该位置；取消、多指打断不跳转。保留拖动前的暂停/播放状态；未就绪、无时长或不可定位的媒体不执行跳转。
- 双指向外张开进入清屏，隐藏视频说明、右侧互动控件及相关渐变遮罩；双指缩合或系统返回可恢复。清屏在同一播放流切换视频时保留，进度条、弹幕原设置和导航入口不变。
- 视频页系统状态栏背景透明，保留时间、电量及系统手势；推荐页底部应用导航与系统导航栏跟随视频底部取色，深色处理保证文字可读。独立视频页同步系统导航栏；SurfaceView 不支持取帧时回退封面/黑色。其他导航页面保持原主题。
- 底部信息玻璃卡内点击头像进入作者主页；右侧集中式玻璃操作栏可关注、点赞、收藏、评论、分享及进入更多操作。评论在窄屏从底部打开，可点击空白、关闭按钮或下拉顶部手柄关闭；宽横向窗口采用侧边面板。
- 直播上下滑动切换房间，点画面显示暂停、关注、指定房间及设置等触控入口；失败时可点击重试。
- 搜索页支持手机键盘输入和历史关键词横向滑动；我的页面支持账号管理、历史、收藏和原播放设置。
- 长按已保存的账号卡片可以移除账号；分享视频调用 Android 系统分享面板。
- 使用 Android 系统返回键/返回手势返回上一级，不依赖遥控器。
- 关于页面仅显示本地安装版本，不连接更新服务器；新版本从 GitHub Releases 手动安装。

## 环境与兼容性

- Android 6.0（API 23）及以上，compileSdk 35、targetSdk 34。
- Java 8 源码，构建使用 JDK 17、Gradle 8.9、Android Gradle Plugin 8.7.3、Android Build Tools 35.0.0。
- 使用原生屏幕密度与系统字体比例、状态栏及导航栏，不再强制横屏或修改设备密度。支持常规全面屏和系统软键盘。
- 保留原应用 ID `ink.pengfei.douyin`、本地配置及账号数据存储结构。原版本号 `2.0.6` / versionCode 2006 保持不变。若发布新版本请同步更新 `build.gradle` 与 `build.sh` 的默认版本值、或设置对应环境变量。
- 只有使用相同应用 ID、相同签名密钥且版本号允许时才能覆盖安装并保留原数据。不同签名无法直接替换。
- 不承诺不同系统品牌、设备解码器、第三方网络接口和所有权限限制在未经真机验证时完全一致。

## GitHub Actions 自动构建

工程包含 `.github/workflows/release.yml`，不需要使用 Android Studio 才能在 GitHub 构建。解压后将 **NLdy 目录里面的全部文件** 提交到仓库根目录（包括隐藏的 `.github` 目录）。

### 先在 Actions 测试构建（推荐）

1. 在 GitHub 仓库的 **Actions** 页面选择 **NLdy Release**。
2. 点击 **Run workflow**。工作流会安装 JDK、SDK、Gradle，执行静态检查、播放手势 JVM 回归测试并构建 Release APK。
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
sh build.sh
```

产物：`build/distributions/NLdy-2.0.6.apk`；R8 映射：`build/outputs/mapping/release/mapping.txt`。

正式签名的本地构建请先设置环境变量 `NLDY_KEYSTORE`（JKS 完整路径）、`NLDY_STORE_PASSWORD`、`NLDY_KEY_ALIAS`、`NLDY_KEY_PASSWORD` 和 `NLDY_REQUIRE_RELEASE_SIGNING=true`，然后执行同一个脚本。所有环境变量只能在可信环境中设置。

Release 启用 `android.enableR8.fullMode=true`、`minifyEnabled true`、`shrinkResources true`，并使用默认优化规则、Media3 库随附规则以及项目补充规则。CI 构建检查 R8 mapping 文件存在，并执行 APK 签名与对齐校验。

## 验证说明

本次 UI 重构已通过全部 58 个 Java 文件的 Java 8 语法解析、资源 XML/清单与 R8 配置静态检查、42 项原播放手势与定位回归检查，以及 94 项玻璃颜色、采样索引、窄屏/宽屏评论 Sheet 几何检查。当前工作环境只有 JDK，缺少 Gradle、Android SDK 与模拟器，无法执行真正的 assembleRelease、R8 或设备安装运行；首次提交后必须通过 GitHub Actions 构建，并按 [测试清单](docs/TESTING.md) 进行真机验证。

诊断日志沿用原内部路径和标签，参见 [调试指南](docs/DEBUG.md)。

## 致谢

感谢以下社区贡献者与开源项目对 **NLdy 2.0** 的直接贡献与启发：

- **[@benjamin1108](https://github.com/benjamin1108)**（[PR #11](https://github.com/Amor5207/douyin-tv/pull/11)）：贡献了 YouTube TV 风格冷启动选号与多账号免密切换、TicketGuard 认证推荐流、云端历史去重、原生 HUD 交互与播放进度记忆等核心思路与实现。
- **[@clxiny](https://github.com/clxiny)**（[PR #9](https://github.com/Amor5207/douyin-tv/pull/9)）：贡献了关注博主与指定直播间直达播放功能，以及窗口自适应缩放修复。
- **[@ForthgoerGa](https://github.com/ForthgoerGa)**（[PR #5](https://github.com/Amor5207/douyin-tv/pull/5) / [PR #6](https://github.com/Amor5207/douyin-tv/pull/6) / [PR #7](https://github.com/Amor5207/douyin-tv/pull/7)）：贡献了 HEVC/4K 硬件解码、SurfaceView 播放优化、原搜索基础框架、推荐流持久化去重与签名观看历史上报。
- **Glasmio**（NEORUAA，Apache-2.0）：用户提供的视觉规范、设计参考与材质角色；本项目使用独立 Java 实现，不打包 Glasmio 的 Compose 库或 Apple 参考素材。
- **[AndroidX Media3 (ExoPlayer)](https://github.com/androidx/media)**：提供稳定高效的视频与直播流硬件解码播放内核。
- **[ZXing](https://github.com/zxing/zxing)**：提供本地轻量二维码生成能力（扫码登录）。

---

## 使用声明

本项目仅供个人学习与研究使用，与抖音及其关联公司无关，未获其任何授权或背书。项目本身不提供、不存储、不分发任何视频或直播内容，所有媒体资源与内容版权归原权利人所有。登录凭证仅保存在使用者本地设备，可随时退出或清除。

## 开源协议

本项目采用 [GNU General Public License v3.0](LICENSE) 开源协议。
