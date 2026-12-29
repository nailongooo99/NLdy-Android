# NLdy 唯一视觉规范：Glasmio

## 边界与来源
只依据用户提供的 Glasmio-main 源码设计自定义 UI；Awe 仅作为此前确立的视频操作逻辑参考。使用 Glasmio 的默认 GlassColors 红色 accent 分支（不是另一个品牌的强调色）。
源代码 Glasmio 为 Apache-2.0，出处与许可证附在 third_party/glasmio。NLdy 的 Java 业务内核、Kotlin/Compose 控件布局、API 23 下采样背景、原有图标和品牌资源保留。

| Glasmio 源文件 | NLdy 共享入口 |
| --- | --- |
| glasmio-core/.../GlassTokens.kt | GlasmioTokens.java：深浅语义色、container alpha、regular/prominent、gray4/5、separator |
| glasmio-core/.../GlasmioTheme.kt | GlasmioTokens.java、GlasmioSolidDrawable.kt：8/16/26/38/44dp 圆角角色；16dp 页面留白、48dp 控件、64dp 导航 |
| docs/design/typography.md | Ui.applyTextPreset、GlassText：默认语义字号、字重、跟踪、行高；尊重 Android 字体缩放与 CJK 系统字体 |
| docs/native-materials.md | GlassMaterial.kt：语义 regular/prominent 叠色，原文档 max-luma 与 chroma correction；低频样本回退 |
| glasmio-ui/.../GlassBottomBar.kt | GlassDockView.kt、DockGlassBackdrop.kt：胶囊、背景实时取样、10% 静止选中透镜、强调色图标、10sp 标签、GlasmioMotion spring |
| glasmio-ui/.../IosInputs.kt、GlassSearchBar.kt | 搜索、账号验证、指定直播间：继承同一语义色、字段高度、文字与轮廓 |
| glasmio-scaffold/.../GlasmioPullToRefreshBox.kt | GlasmioProgressDrawable：8 辐条/45°、125ms 步进、自定义进度图形 |

## 页面接入范围（源代码检查）
- 推荐播放、独立播放、清屏、详情、评论、工具：Compose 与 View 混合，统一使用 GlasmioTokens、GlassMaterial/GlassShape，视频深色语义角色。两种主题下评论、加载、错误反馈保持可读。
- 主导航：局部背景取样、模糊、曲面位移与选中透镜；个人页分段入口仍使用静止语义胶囊。没有其他品牌色渐变选中块。
- 搜索、关注、直播浏览、直播播放器、账号选择、登录/验证码、作者主页、设置及对话框：使用 Ui 公共入口、相同语义色、连续曲线、文本预设与自定义加载指示器。
- 封面与头像裁切使用 RoundFrame，共享连续曲线或圆形；原图片内容、品牌标识、二维码对比度不变。
- 点赞反馈移除旧多色粒子，只保留语义强调色、光环/弹性反馈。
- 宿主 Android 主题仍为无 ActionBar 的系统基础主题，以便 IME、窗口和输入法兼容。未采用 Material/其他厂商组件的自定义外观；系统分享、键盘、权限框与系统导航仍由系统绘制。

## Android 适配决策与未验证范围
- 普通带圆角的应用自绘组件按来源形状规格归类。小标记、原图形质量、二维码对比度和系统必要控件不强行改变内容。
- Glasmio 参考值统一抽象，旧设备使用同一设计语言的 Canvas/Drawable 回退。连续曲率为可移植近似，不包含原库的 Capsule 依赖、完整 RuntimeShader/RenderEffect、完整的原生逐像素折射或动态透镜源录制；主导航独立使用低分辨率背景采样与空间折射适配。没有搬入完整 Glasmio 依赖或 Apple 素材。
- 文字采用 Android 字体并保持正负 tracking；小标题、按钮等按来源最接近语义字号，不修改系统字体选择。浅色上小号红字对比度采用同一强调色的衍生深色，不新增语义主题。
- 播放、进度拖动、锁速、双指清屏和详情视口逻辑延续上一版本。账号、网络和存储业务不改动。
- 验证：44 项新增设计计算测试、95 项玻璃几何/色值测试、42 项播放手势测试；225 项底栏光学与采样测试；60 个 Java 源文件语法检查和 10 个 Kotlin 源文件接入静态检查通过。CI 运行这些检查后继续 Kotlin/JUnit、R8 Full Release 构建与签名校验。
- 本环境缺少 Android SDK、Gradle/Kotlin 编译器与模拟器，未确认 Kotlin/Android 实际类型编译、APK 签名或厂商真机渲染。不能声称全部页面外观通过逐像素对照。请先跑 Actions 再执行 TESTING.md 中真机专项。
