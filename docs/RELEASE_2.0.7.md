# NLdy 2.0.7 源码交付与验证记录

## 变更范围

基于用户上传的 NLdy 2.0.6 完整源码修改；包名、网络接口、账户、权限、签名配置和既有业务入口保留。版本升级到 2.0.7（2007），便于 GitHub Release 和覆盖安装。Awe 1.1.2 只作为交互参考；视觉和材质以 COUI 2.3.0 源码、原库组件和原库预设为准。

| 项目 | 修改 |
|---|---|
| 推荐/播放控制 | FeedView、VideoPage、WatchChromeView 明确当前页、预热页、浮层的控制权；临时倍速提示独立于常驻底栏 |
| 工具菜单 | 读取右下角工具按钮的位置，向上弹出，保持 14 项既有功能及滚动、关闭 |
| 倍速 | 左右长按固定 2×，上滑松手锁定，下滑松手解锁；取消不改变锁定 |
| 视频网格 | 主页/关注、搜索结果、我的、作者主页分别保存列数；默认 3，可设 2–5，极窄屏安全降列 |
| COUI | 原版 ChipTabRow、渐进模糊顶栏、悬浮导航、播放胶囊底栏材质、工具弹窗材质；保留旧 View 的 COUI 语义适配 |
| 发布 | full / compat 两种 Release、R8 Full 与资源收缩、签名验证及 GitHub Actions 构建；新增网格回归门禁 |

## 在当前环境实际执行的检查

- `python3 -S tools/check_project.py`：通过。 PASS: NLdy 2.0.7 ownership, gesture, COUI materials, responsive grid and version wiring.
- `java tools/ParseJava.java src`：通过。 Parsed 61 Java files, syntax errors: 0
- `sh tools/test_playback_gestures.sh`：通过。 PASS: 60 playback gesture and seek checks.
- `sh tools/test_glass_policy.sh`：通过。 PASS: 95 glass geometry and colour checks.
- `sh tools/test_coui_tokens.sh`：通过。 PASS: 40 COUI source-token and fallback checks.
- `sh tools/test_dock_capture.sh`：通过。 PASS: 59 COUI backdrop capture size and cadence checks.
- `sh tools/test_grid_layout.sh`：通过。 PASS: 341 grid preference and layout checks.
- `sh -n build.sh`：通过。

以上纯 JVM 用例累计 595 项（60+95+40+59+341），并通过 Java 源码语法解析、项目静态检查及构建脚本语法检查。它们不等同于 Android 运行时测试。

## 构建与真机验证边界

已尝试 `sh build.sh`，当前执行环境没有 Android SDK（`ANDROID_SDK_ROOT` / `ANDROID_HOME` 未设置）。因此没有完成 Android/Kotlin 全量编译、依赖解析、JUnit Release 任务、R8 实际运行、APK 签名和安装测试，也没有真机截图。CI 脚本保留这些真实门禁，失败会停止构建。

Android 13+ 的 full 变体依赖 COUI blur 2.3.0 并在可捕获、着色器可用时开启原库模糊；旧系统、硬件取样不可用等情形回退，不以伪造的实时模糊代替。当前播放胶囊使用限频帧样本，而非逐帧系统级玻璃。旧 Java 控件并非全部迁移为上游 Compose 组件；未经设备对照，不能保证整个应用逐像素一致、所有系统品牌无差异或零卡顿。

下一步：在仓库 Actions 手动运行工作流；成功后下载两种 APK，按 `docs/TESTING.md` 在真机验收，确认签名配置后再发布 `v2.0.7`。

## Git 提交建议

fix: 修复推荐页常驻控制与双向倍速锁定，优化工具上展及 COUI 材质，新增独立视频网格设置并升级 2.0.7
