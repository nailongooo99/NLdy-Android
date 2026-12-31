package ink.pengfei.douyin.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import io.github.suqi8.coui.kmp.blur.ProgressiveBlur
import io.github.suqi8.coui.kmp.blur.progressiveTextureBlur
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import androidx.compose.ui.unit.IntSize
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.ViewBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import ink.pengfei.douyin.ui.Ui
import kotlin.math.roundToInt

internal const val COUI_BLUR_INCLUDED = true

/** API 33+ only: original COUI backdrop recording and view-blur material. */
@Composable
internal fun DockMaterialHost(frame: ImageBitmap?, content: @Composable () -> Unit) {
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
            content = content,
        )
    }
}

private fun MaterialBackdropSpec.toStyle() = ViewBlurStyle(
    blurRadiusPx = blurRadiusPx, layer1 = layer1, mode1 = mode1, layer2 = layer2, mode2 = mode2,
)

@Composable
internal fun ProgressiveTopMaterial(frame: ImageBitmap?, content: @Composable () -> Unit) {
    val recording = rememberLayerBackdrop(backgroundColor = Color(Ui.BG), onDraw = {
        frame?.let { drawImage(it,dstSize=IntSize(size.width.roundToInt().coerceAtLeast(1),
            size.height.roundToInt().coerceAtLeast(1))) }
    })
    Box(Modifier.fillMaxSize()) {
        if (frame != null && isRuntimeShaderSupported()) {
            Box(Modifier.matchParentSize().layerBackdrop(recording))
            Box(Modifier.matchParentSize().progressiveTextureBlur(
                backdrop=recording,shape=RectangleShape,blurRadius=24f,gradient=ProgressiveBlur.Top))
        }
        content()
    }
}

@Composable
internal fun ToolPopupMaterial(frame: ImageBitmap?, shape: Shape, content: @Composable () -> Unit) {
    val recording = rememberLayerBackdrop(backgroundColor = Color(Ui.VIDEO_FILL), onDraw = {
        frame?.let { drawImage(it,dstSize=IntSize(size.width.roundToInt().coerceAtLeast(1),
            size.height.roundToInt().coerceAtLeast(1))) }
    })
    val enabled = frame != null && isRuntimeShaderSupported()
    Box(Modifier.fillMaxSize()) {
        if (enabled) Box(Modifier.matchParentSize().layerBackdrop(recording))
        Box(if (enabled) Modifier.fillMaxSize().couiMaterialBlur(recording,
            MaterialBlurDefaults.popup(isDark=true),shape)
            else Modifier.fillMaxSize().background(Color(ink.pengfei.douyin.ui.CouiTokens.DARK.elevatedBackground),shape)) { content() }
    }
}

@Composable
internal fun WatchPillMaterial(frame: ImageBitmap?, shape: Shape, content: @Composable () -> Unit) {
    val recording = rememberLayerBackdrop(backgroundColor = Color(Ui.VIDEO_FILL), onDraw = {
        frame?.let { drawImage(it,dstSize=IntSize(size.width.roundToInt().coerceAtLeast(1),
            size.height.roundToInt().coerceAtLeast(1))) }
    })
    val enabled = frame != null && isRuntimeShaderSupported()
    Box(Modifier.fillMaxSize()) {
        if (enabled) Box(Modifier.matchParentSize().layerBackdrop(recording))
        Box(if (enabled) Modifier.fillMaxSize().couiViewBlur(
            backdrop=recording,style=ViewBlurDefaults.frameworkBottomBar(true),shape=shape)
            else Modifier.fillMaxSize().background(Color(ink.pengfei.douyin.ui.CouiTokens.DARK.container),shape)) { content() }
    }
}

/** Original BottomSheet material preset, separate from a toolbar's ViewBlur. */
@Composable
internal fun NativePanelMaterial(frame: ImageBitmap?, shape: Shape, sheet: Boolean) {
    val fallback = Color(ink.pengfei.douyin.ui.CouiTokens.DARK.elevatedBackground)
    val recording = rememberLayerBackdrop(backgroundColor = Color.Black, onDraw = {
        frame?.let { drawImage(it,dstSize=IntSize(size.width.roundToInt().coerceAtLeast(1),
            size.height.roundToInt().coerceAtLeast(1))) }
    })
    val enabled = frame != null && isRuntimeShaderSupported()
    Box(Modifier.fillMaxSize()) {
        if (enabled) {
            Box(Modifier.matchParentSize().layerBackdrop(recording))
            Box(if (sheet) Modifier.matchParentSize().couiMaterialBlur(recording,
                MaterialBlurDefaults.bottomSheet(isDark=true),shape)
                else Modifier.matchParentSize().couiViewBlur(recording,
                    style=ViewBlurDefaults.frameworkBottomBar(true),shape=shape))
        } else Box(Modifier.matchParentSize().background(fallback,shape))
    }
}
