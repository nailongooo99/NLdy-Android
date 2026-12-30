> 历史迁移说明（仅记录从 Java 到 Compose 的过程；界面规范已由 COUI 2.3.0 取代）。当前规则见 [COUI_DESIGN_CONTRACT.md](COUI_DESIGN_CONTRACT.md)。

# Kotlin / Compose 播放体验迁移

## 边界

此次将主要视频 UI、主导航和材质真实迁移至 Kotlin/Jetpack Compose。未将 Java 网络、模型、账号、播放解码、预加载、历史及分页业务机械翻译，其他页面沿用上一版统一玻璃材质。不是从零替换播放器，也不是全工程纯 Kotlin。Compose Foundation 负责布局、文字、状态和交互语义，未采用 Material 主题。

| 源码（kotlin/ink/pengfei/douyin/） | 职责 |
| --- | --- |
| ui/GlassMaterial.kt | 全应用共享的 Kotlin 玻璃 Drawable、连续圆角、分层光泽和小样本色彩 |
| ui/compose/GlassWidgets.kt | 原图标/图片桥接、可访问性文本、触控键 |
| ui/compose/WatchChromeView.kt | 作者、进度、点赞组合胶囊，工具与详情，清屏控制、手势分类、进度反馈 |
| ui/compose/WatchPolicy.kt | 无 Android 依赖的拖拽、方向、锁速和布局策略 |
| ui/compose/WatchDetailHeader.kt | 详情、作者、关注、点赞、收藏、分享、设置 |
| ui/compose/WatchToolPanel.kt | 可滚动工具菜单与现有业务回调 |
| ui/compose/WatchAmbientView.kt | 复用既有帧取色的低频动态背景 |
| ui/compose/GlassDockView.kt | 非播放主页面的 Compose 五项导航 |

Java MainActivity、PlayerActivity 使用 ComponentActivity 提供 ComposeView 生命周期与保存状态宿主。VideoPage 仍拥有播放器实例、定位事务、代际保护和视频尺寸计算；FeedView 管理切换、面板、手势与预加载。详情面板只修改现有播放器视口，不创建第二个播放器。打开面板时临时单条循环，关闭恢复用户自动切换配置。

## 交互原则

参考用户提供的 Awe 播放源码中的内容优先、控制胶囊、进度填充、功能收纳与速度操作原则。采用 NLdy 原图标、Glasmio 参考设计参数、独立 Kotlin/Compose 实现；没有移植 Awe SwiftUI/图形素材。工具打开真实已有功能。原项目没有私信或图集业务支持，未制作虚假的私信按钮；双指仍沿用原 NLdy 清屏行为，不实现 Awe 图集缩放。
 
- 胶囊横向拖动按相对距离定位，取消、多指打断不提交；无时长/不可定位不跳转。
- 胶囊向上拖动、点击作者说明或辅助详情按钮打开详情。点击头像进入主页。
- 画面空白处单击暂停，双击点赞；上下滑切集；左右长按临时 2×，向上滑松手锁 2×，再次长按任意一侧向下滑松手解锁；选择倍速也能取消当前播放流锁定。
- 设置/详情/菜单分别有真实回调，返回优先关闭面板或退出清屏；推荐页频道入口收纳到工具。
- ComposeView 随宿主生命周期挂载、脱离时释放 Composition；两块小控件不会替代视频 Surface。
- 清屏保留退出、时间、暂停、倍速控制；宽屏上限制控件宽度，窄屏改为堆叠布局。
 
## 构建与验证

minSdk 23/targetSdk 34，compileSdk 35；Kotlin 2.0.21，Compose 1.7.6，AGP 8.7.3，Gradle 8.9，JDK 17。保持应用 ID、原版本号、签名流程、R8 Full、代码及资源压缩、原 Media3 依赖。默认版本号未擅自递增。

在具备完整 Android 环境的 GitHub Actions 中执行 testReleaseUnitTest 和 assembleRelease；两者任一失败不发布，之后进行 mapping、签名和 zipalign 检查。

本环境验证：59 Java 源文件语法解析、9 Kotlin 源文件接入静态检查、42 原手势 JVM 回归、95 材质 JVM 回归通过。由于缺少 Android SDK、Gradle 和 Kotlin 编译环境，新增 Kotlin JUnit 用例、实际 R8 和真机仍须在 CI/设备验证，不能把静态通过等同于运行通过。

本次视觉规范追加校验：

- `sh tools/原旧版 token 测试`：PASS（44 项语义角色、字号、圆角及亮度计算检查）。
- Android SDK、Gradle 与 Kotlin/Compose 编译仍须 CI；真机外观与 GPU 折射未验证。
- 详见 [GLASMIO_DESIGN_CONTRACT.md](GLASMIO_DESIGN_CONTRACT.md)。
