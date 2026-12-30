# 手机端发布前验证清单

## 已自动检查

- AndroidManifest.xml 全部六个 Activity 竖屏、手机 Launcher 入口、无 TV banner 和更新安装权限。
- 所有资源 XML 可解析，应用名称为 NLdy。
- 全部 Java 文件通过 Java 8 语法解析。
- 不含显式 D-Pad / 游戏手柄快捷键、旧局域网遥控服务及活动、云端更新检测模块的引用。
- R8 Full Release 构建配置与 CI 工作流存在，Shell / YAML 可解析。

- 播放手势 JVM 回归：双侧区域、张合阈值、进度映射、零时长与边界值。运行 `sh tools/test_playback_gestures.sh`。

## Actions 构建验证

- [ ] 手动 Run workflow，确认 assembleRelease 成功。
- [ ] mapping.txt 存在；apksigner 和 zipalign 校验通过。
- [ ] 安装测试 APK；正式发布使用永久签名（不使用测试密钥）。
- [ ] 使用正式签名验证旧版本覆盖安装、账号数据保留。

## 真机功能

- [ ] 在至少 320dp/360dp/412dp 宽度和较大手机字体上检查导航、登录页、评论、设置、账号与作者页面。
- [ ] 游客推荐、扫码登录、短信验证、切换账号、退出账号、长按删除账号。
- [ ] 切换直播/关注/推荐/搜索/我的。上下滑动、播放暂停、快进/退、双击点赞、互动和更多操作。
- [ ] 推荐及独立视频播放页：单击暂停与继续；快速双击仅点赞，不误暂停。
- [ ] 左右空白区域长按显示 2×；在 0.75× / 1.5× 等非默认速度下松手恢复，取消、切集及退后台不残留临时倍速。
- [ ] 胶囊相对拖动至开头、中点和结尾，检查目标时间、定位及拖动前播放/暂停状态；两指干扰或系统取消不跳转、不误滑切。
- [ ] 双指张开隐藏作品信息及互动入口、保留清屏控制，缩合或返回恢复；清屏切集、暂停继续、进度拖动及弹幕原设置均正常。
- [ ] 透明状态栏不遮挡顶端弹幕；深浅视频切换时底部导航颜色可读，切换到非推荐页恢复主题；测试手势/三键导航、刘海屏、API 23 封面回退、API 24+ SurfaceView 和 TextureView。
- [ ] 搜索输入/IME、历史词、结果滚动加载，关注作者/个人主页及播放。
- [ ] 直播切换、指定房间、关注、弹幕与播放设置、重试。
- [ ] 分享面板、评论的关闭与系统返回键/手势。
- [ ] 后台切回、锁屏恢复和弱网；检查音视频是否继续占用资源。
- [ ] 旋转手机（普通手机维持竖屏），验证多窗口和系统导航栏没有遮挡。
- [ ] 小米/荣耀/华为/OPPO/vivo/三星等不同系统实际安装及软键盘、后台限制、媒体解码表现。
- [ ] 确认应用设置里没有检查更新入口，启动时无云端应用更新请求和局域网遥控监听端口。

注意：静态检查不等于 APK 编译成功或真机运行通过。第三方接口可能独立变更，仍需要实测。


## COUI 2.3.0 验收

- 静态检查：`python3 tools/check_project.py`、`java tools/ParseJava.java src`。
- JVM 测试：`sh tools/test_playback_gestures.sh`、`sh tools/test_glass_policy.sh`、`sh tools/test_coui_tokens.sh`、`sh tools/test_dock_capture.sh`。
- CI：`sh build.sh` 会执行 testFullReleaseUnitTest、testCompatReleaseUnitTest、assembleFullRelease、assembleCompatRelease，并分别检查 APK 的 minSdk、mapping、签名与对齐。
- 真机矩阵与视觉验收见 [COUI_DESIGN_CONTRACT.md](COUI_DESIGN_CONTRACT.md)。
- 当前环境未完成 Android/Kotlin 与 R8 构建或真机测试。

## 2.0.7 补充验收（真机必做）

- [ ] 推荐页连续播放、自动切集、手动快速划动、前后台恢复、播放失败重试、打开/关闭工具与详情，检查底部控制不会无故隐藏。
- [ ] 从右下角打开工具，确认从按钮上方弹出并保留全部 14 项；小屏、分屏、系统字号放大时能滚动到底；点外部和返回键收起。
- [ ] 设置默认倍速 0.75× 或 1.5×，左右分别长按上滑松手锁 2×，再次长按下滑松手恢复；普通松手、横向移动、ACTION_CANCEL、多指干扰不误锁/解锁。
- [ ] 四项列数默认 3；分别切换 2/4/5 列，检查搜索、关注、我的历史/点赞/收藏/作品及作者主页，返回和重启后持久化；窄窗口不溢出。
- [ ] Android 13+ full：核验原版 COUI ChipTabRow、渐进模糊顶栏、悬浮底栏、工具和播放胶囊材质；硬件取样失败时回退。Android 6–12 compat：检查实色/渐变回退及无 shader 崩溃。
- [ ] 通过 GitHub Actions 的 fullRelease/compatRelease 编译、JUnit、R8、资源收缩、签名及安装包验证；然后在不同品牌系统实机播放验证。
