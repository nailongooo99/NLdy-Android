package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.TextureView
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.IntSize
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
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
import kotlin.math.roundToInt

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
    private val capture = DockGlassBackdrop(context) { frame = it }
    private val labels = listOf("直播","关注","推荐","搜索","我的")
    private val icons = listOf(COUIIcons.AppRecording, COUIIcons.Community, COUIIcons.Play,
        COUIIcons.Search, COUIIcons.Contacts)

    init {
        clipChildren = false
        clipToPadding = false
        // The capture view has no visual output and never receives input.
        addView(capture, LayoutParams(-1,-1))
        addView(ComposeView(context).apply {
            id = View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { DockContent() }
        }, LayoutParams(-1,-1))
    }

    fun setSelection(value: Int) {
        selectedTab = value.coerceIn(labels.indices)
    }
    fun setBackdropSource(page: View?, live: LiveTextureSource?) = capture.setSource(page,live)
    fun setBackdropActive(active: Boolean) = capture.setActive(active)

    @Composable private fun DockContent() {
        val dark = Ui.dark()
        val colors = remember(dark) { if (dark) darkColorScheme() else lightColorScheme() }
        COUITheme(colors = colors) {
            val supported = isRuntimeShaderSupported()
            val recording = rememberLayerBackdrop(backgroundColor = Color(Ui.BG), onDraw = {
                frame?.let { image ->
                    drawImage(image, dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1),
                        size.height.roundToInt().coerceAtLeast(1)))
                }
            })
            val provider = remember(recording, supported, frame != null) {
                if (supported && frame != null) object : MaterialBackdropProvider {
                    override fun materialBackdrop(spec: MaterialBackdropSpec, shape: Shape): Modifier =
                        Modifier.couiViewBlur(backdrop = recording, style = spec.toStyle(), shape = shape)
                    override fun animatedMaterialBackdrop(spec: () -> MaterialBackdropSpec, shape: Shape): Modifier =
                        Modifier.couiViewBlur(backdrop = recording, style = { spec().toStyle() }, shape = shape)
                } else null
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (provider != null) Box(Modifier.matchParentSize().layerBackdrop(recording))
                CompositionLocalProvider(
                    LocalCOUIMaterialEffectEnabled provides true,
                    LocalMaterialBackdrop provides provider,
                ) {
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

    private fun MaterialBackdropSpec.toStyle() = ViewBlurStyle(
        blurRadiusPx = blurRadiusPx, layer1 = layer1, mode1 = mode1, layer2 = layer2, mode2 = mode2,
    )
}
