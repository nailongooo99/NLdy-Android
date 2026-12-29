# NLdy 玻璃 UI 实现与验证

## 设计依据

以用户提供的 Glasmio-main 源码（README 标注 0.1.7）为唯一新 UI 材质参考，保留 NLdy 自有品牌图、图标与业务结构。

| Glasmio 源文件 | NLdy 实现 |
| --- | --- |
| `glasmio-core/src/main/java/io/github/neoruaa/glasmio/core/GlassTokens.kt` | `Ui.java`：分组背景、层级色、语义强调色；浅色 #F2F2F6 / #FFFFFF，深色 #000000 / #1C1C1E；分隔线使用语义灰 |
| 同文件的 `GlassDimensions` | `GlassMaterial.kt`：16dp 紧凑、26dp 常规、38dp Sheet、48dp 控件与 64dp 导航，胶囊轮廓和细边缘光 |
| `docs/design-reference.md`、`docs/native-materials.md` | 自有 Canvas 光学近似：连续切线曲线、扩散底色、渐层面、双向边缘高光，常规/突出两个状态及按压反馈 |
| `docs/ios-sheet-motion.md`、`docs/interaction-performance.md` | 窄屏底部评论 Sheet、宽屏侧置、专用拖拽柄、关闭回到视频信息；延续生命周期与请求失效机制 |
| `docs/design/typography.md`、`docs/components.md` | 系统字体、常规 17sp 列表标题、52dp 最小设置行、16dp 内容安全留白、胶囊操作栏及选中状态 |

不移植 SF Pro、SF Symbols、苹果壁纸或私有 UIKit 实现。Glasmio 项目为 Apache-2.0；仅参考公开规范与几何参数，Kotlin 自有组件不含 Glasmio Compose 源码。

## 交互范围

- 推荐与独立播放页共用 VideoPage 和 Kotlin Compose WatchChromeView：组合式控制胶囊、工具和详情入口，进度填充支持相对拖动。
- 保持单击暂停/继续、双击点赞、左右长按临时 2×、双指清屏、切集、播放与旋转设置、分享等既有处理路径。
- 五项主导航保持原顺序与路由；推荐播放时隐藏，收纳至工具中的频道选择。
- 评论接口、分页、回复与主播功能仍走原逻辑；底部手柄下拉关闭，不将整个评论列表手势用于关闭。
- 搜索、关注、个人、设置、登录、多账号选择、作者资料及直播共用统一色板和控件几何；没有新增账号权限。
- 系统分享面板仍由 Android 提供，不仿制各厂商系统界面。

## 兼容策略

- minSdk 23 不变；玻璃使用成熟 Canvas、Drawable、Bitmap API。主要播放控件与导航为 Compose，玻璃 Drawable 由 Kotlin 实现；未增加 NDK、AGSL 或其他 UI 设计语言。
- VideoPage 复用已有的 16×16 两秒一次视频颜色采样；TextureView 可读时使用现有采样，API 24+ SurfaceView 使用原 PixelCopy 分支，无法取帧时沿用封面或深色 fallback。每个玻璃控件仅保存自有 8×8 预滤波小图，不保留原视频帧。
- 材质是低频预滤波采样 + 色面/光边近似，并非逐帧实时背景折射。安全 Surface、旧型号和厂商驱动不保证可读取帧。普通页面与无法取样的视频控件使用稳定着色和高对比前景。
- 评论根据实际容器宽高确定底部/侧边布局，纯几何函数有 JVM 回归。用户字体、Android 手势导航和账号签名兼容路径未更改；主 Activity 仍遵守原竖屏策略。
- 应用 ID、版本、签名流程、Media3 核心依赖、模型与网络代码均不变。正式版本须使用旧版永久签名。

## 本地验证记录

| 项目 | 结果 |
| --- | --- |
| `python3 tools/check_project.py` | PASS — 6 个 Activity、59 个 Java 文件，清单、资源与 R8 Full 配置 |
| `java tools/ParseJava.java src` | PASS — 59 个文件，0 项 Java 语法错误（非 Android 类型检查） |
| `sh tools/test_playback_gestures.sh` | PASS — 42 项 |
| `sh tools/test_glass_policy.sh` | PASS — 95 项 |
| `sh -n build.sh` / 测试脚本语法 | PASS |
| `sh build.sh` | 未运行到编译阶段：当前环境无 Gradle 8.9、Android SDK；未生成 APK |
| 设备交互和像素对照 | 未在模拟器或真实设备验证 |

CI 已加入玻璃计算回归测试，保留原 R8 Full Release、mapping、签名验证和 zipalign 流程。上传代码后先运行手动 Workflow，按 TESTING.md 逐项安装验证，再发布。

本次 Kotlin/Compose 增量迁移的详细边界与尚未运行的新增测试见 [COMPOSE_MIGRATION.md](COMPOSE_MIGRATION.md)。

本次视觉规范追加校验：

- `sh tools/test_glasmio_tokens.sh`：PASS（44 项语义角色、字号、圆角及亮度计算检查）。
- Android SDK、Gradle 与 Kotlin/Compose 编译仍须 CI；真机外观与 GPU 折射未验证。
- 详见 [GLASMIO_DESIGN_CONTRACT.md](GLASMIO_DESIGN_CONTRACT.md)。
