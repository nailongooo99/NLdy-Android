package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.TextureView
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.AppRecording
import io.github.suqi8.coui.kmp.icon.extended.Community
import io.github.suqi8.coui.kmp.icon.extended.Contacts
import io.github.suqi8.coui.kmp.icon.extended.Play
import io.github.suqi8.coui.kmp.icon.extended.Search
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import ink.pengfei.douyin.ui.Ui

/**
 * COUI 2.3.0 floating navigation: real upstream component (no custom selection lens).
 * The Java page supplies a bounded raster capture; only that sibling is recorded as
 * a COUI LayerBackdrop. COUI itself applies blur, blend modes, edge/shadow and touch motion.
 */
class GlassDockView(context: Context, private val onTab: OnTab) : FrameLayout(context) {
    fun interface OnTab { fun select(index: Int) }
    fun interface LiveTextureSource { fun currentTexture(): TextureView? }
    private var selectedTab by mutableIntStateOf(2)
    private var frame by mutableStateOf<ImageBitmap?>(null)
    private val capture = if (COUI_BLUR_INCLUDED) DockGlassBackdrop(context) { frame = it } else null
    private val labels = listOf("直播","关注","推荐","搜索","我的")
    private val icons = listOf(COUIIcons.AppRecording, COUIIcons.Community, COUIIcons.Play,
        COUIIcons.Search, COUIIcons.Contacts)

    init {
        clipChildren = false
        clipToPadding = false
        // The capture view has no visual output and never receives input.
        capture?.let { addView(it, LayoutParams(-1,-1)) }
        addView(ComposeView(context).apply {
            id = View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { DockContent() }
        }, LayoutParams(-1,-1))
    }

    fun setSelection(value: Int) {
        selectedTab = value.coerceIn(labels.indices)
    }
    fun setBackdropSource(page: View?, live: LiveTextureSource?) { capture?.setSource(page,live) }
    fun setBackdropActive(active: Boolean) { capture?.setActive(active) }

    @Composable private fun DockContent() {
        val dark = Ui.dark()
        val colors = remember(dark) { if (dark) darkColorScheme() else lightColorScheme() }
        COUITheme(colors = colors) {
            DockMaterialHost(frame) {
                FloatingNavigationBar(
                    materialEffect = true,
                    // MainActivity already places the dock above system navigation.
                    defaultWindowInsetsPadding = false,
                ) {
                    labels.forEachIndexed { i, label ->
                        FloatingNavigationBarItem(
                            selected = selectedTab == i,
                            onClick = { onTab.select(i) },
                            icon = icons[i],
                            label = label,
                        )
                    }
                }
            }
        }
    }
}
