# COUI 2.3.0 UI 一致性完善与验证记录

## 本次范围

- 直接对照上传的 `coui-2.3.0.zip`（commit `4b87ffbfca58a8d5faa3952a9c34304c3afc0bf5`）中的 `Colors.kt`、`TextStyles.kt`、`COUIRoundCorner.kt`、`Button.kt`、`TextField.kt`、`Card.kt`、`DialogContentLayout.kt`、`BottomSheetContentLayout.kt`、`ProgressIndicator.kt`、`MaterialBlur.kt`、`ViewBlur.kt` 和 `coui-icons`。
- Java View 采用统一 COUI palette、原版 squircle 路径、源字号/行高和状态颜色，保留键盘输入、验证码过滤、焦点、点击、滚动、播放器手势等原有回调。
- 审查推荐/独立播放、直播、关注、搜索、我的、作者页、账号选择、登录、设置弹窗、评论面板、海报、占位和进度控件。
- 原生图标桥接包含 23 个上游 glyph（34 条路径），没有匹配语义的 NLdy 特有图标保留既有图形。授权见 `third_party/coui/LICENSE` 和 `NOTICE.md`。
- Full API 33+：原版 `FloatingNavigationBar`、`ChipTabRow`、渐进顶栏、工具材质、播放胶囊、直播控制组和评论面板上游材质桥。背景必须可读且可用；评论打开后原有视频 viewport 调整不变，面板位于无视频画面的区域时不会凭空出现视频纹理。
- Compat API 23+：无 coui-blur 依赖，不进行上述玻璃背景采样。旧式玻璃 Drawable 改为 COUI 的语义实色回退，不再绘制仿造的玻璃高光及渐变。原状态栏和播放器环境颜色取样不属于玻璃采样，保持原逻辑。
- Android 系统键盘、系统栏、原生分享、权限提示由系统管理；独立 WindowDialog 无页 backdrop，使用上游窗口弹窗的实色语义/几何，而不是伪造页模糊。
- 活动统一准备深浅原生主题；独立直播 Activity 使用 ComponentActivity 以提供 Compose 生命周期与保存状态所有者，其他账号、网络、视频播放逻辑不改。

## 实际执行结果

| 检查 | 结果 |
|---|---|
| `python3 tools/check_project.py` | PASS（项目、COUI 依赖、全/兼容变体、R8、材质接线与 UI source 检查） |
| `java tools/ParseJava.java src` | PASS（62 个 Java 源文件，语法错误 0；不是 Android 类型检查） |
| `sh tools/test_playback_gestures.sh` | PASS（60 项） |
| `sh tools/test_glass_policy.sh` | PASS（95 项） |
| `sh tools/test_coui_tokens.sh` | PASS（58 项） |
| `sh tools/test_dock_capture.sh` | PASS（59 项） |
| `sh tools/test_grid_layout.sh` | PASS（341 项） |
| `sh -n build.sh`、`sh -n gradlew` | PASS（Shell 语法） |
| 与参考 ZIP 比对原生图标路径 | PASS（34/34 路径原文一致） |
| 与输入 NLdy ZIP 比对 | README 固定提示词原文一致；无项目文件删除；net/model 及除 UI Theme 外 util 文件未修改 |
| `sh build.sh` | 无 Android SDK，无法开始；尚未执行 Gradle Android 编译、Kotlin 类型检查、Release JUnit/R8、签名或安装 |
| 真机/模拟器 | 尚未执行，不能声明视觉 100% 一致或所有设备兼容 |

纯 JVM 回归共 613 项通过；这些测试不等同运行完整 Android App。

## 发布前必要验证

1. GitHub Actions → NLdy Release → Run workflow。在实际 CI 环境验证两个 Release JUnit 任务、R8 Full 编译、签名、zipalign、应用 ID、两个 minSdk 及 mapping 文件。保留原版本号 2.0.7 / 2007，正式发新 tag 前按 README 同步版本号或变量，旧签名不更换。
2. 下载两个 APK。Android 13+ 用 full，Android 6–12 用 compat；确认相同签名可覆盖更新。
3. 至少选一台支持完整材质的 ColorOS/其他 Android 13+ 设备及一台较旧系统，使用浅色、深色、系统模式、大字体和小屏分别检查。
4. 重点检查：推荐/播放胶囊、工具弹窗背景；直播控制组与暂停层；关注/搜索/我的固定顶栏和浮动底栏；评论拖拽关闭与视频 viewport 恢复；搜索、MFA、直播间输入法；设置确认、取消、系统返回；账号选择页及作者页布局。确保控件不遮挡、图标正确、背景不残留、长列表滚动正常。
5. 验证原业务：扫码、切账号、播放/倍速/进度、清屏、搜索、直播、评论分页、关注、收藏、分享、后台恢复。检查 logcat 崩溃及内存；对照上传 COUI demo 截图做逐组件视觉验收。GPU、OEM 系统限制、不可读媒体画面和不同字体渲染差异不以静态测试替代验证。

