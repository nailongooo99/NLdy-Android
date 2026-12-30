# NLdy COUI 2.3.0 设计规范

唯一参考：用户提供 coui-2.3.0.zip（Apache-2.0）。构建依赖固定 2.3.0，不采用另一设计系统，不复制其他应用的品牌素材。

| 来源（COUI 2.3.0） | NLdy 接入 |
|---|---|
| FloatingNavigationBar.kt | 真实上游底栏；56dp 高，88dp 容器，10sp 标签、24dp 图标、选中颜色/滑动选择/按压反馈 |
| MaterialBackdrop.kt + coui-blur/ViewBlur.kt | MaterialBackdropProvider；COUI ViewBlurStyle 原始半径与两层 BlendMode，真实 shader 光影 |
| LayerBackdrop.kt | 记录 Java 页面背景并由 COUI 渲染；禁用自采样、限频、断开时释放 |
| Colors.kt, TextStyles.kt | Java/CouiTokens.java 中语义配色、文字角色；Compose 使用 COUITheme/Text |
| COUIRoundCorner.kt, SquirclePath.kt | 原库 squircle 轮廓，Compose 和 Native Drawable 共享 |
| IconButton.kt, ProgressIndicator.kt | Compose 播放动作键使用原库; Native 加载环遵循 COUILoadingView |

## 兼容及性能
- 同一项目的 full（minSdk 33）和 compat（minSdk 23）变体保持 targetSdk 34、包名、版本、数据、账号、播放器及网络业务。
- Full 版含原库 coui-blur（API 33+），着色器存在时启用真实 COUI 底栏材质。Compat 版不编译或打包 coui-blur，使用 COUI 无背景模糊回退并停止底栏采样；不强行降低库 minSdk。
- Java 页面只截取底栏对应的本应用区域，分辨率最多 540×150；低内存设备 360×100；直播 170/300ms 限频。捕获失败切换到实色，不保留上一页面画面。
- 旧 View 控件为 COUI 语义适配，不是全部上游 Compose 控件。没有真机验证，不能称为逐像素复刻。
- 系统键盘、系统分享、权限弹窗由 Android 控制，无法强制统一各品牌样式。

## 验收
1. 两种主题、系统字号增大、小屏/平板：检查底栏 5 项、无截断、选择和滑动、内容滚到底不被遮挡。
2. Android 13+（full APK）：滚动列表检查材质背景同步、光边与投影；页面切换不显示旧快照；直播、推荐和清屏切换检查无卡顿。
3. Android 6–12（compat APK）：检查官方 fallback、不依赖 Oplus 私有 API、无黑屏与崩溃。
4. 检查所有既有功能、账号切换、搜索、扫码、后台/前台、视频手势、评论、收藏、下载/分享。
5. 做 release 构建，运行 R8 后 APK；记录设备、Android 版本和截图，针对上游 demo 逐项核验。
