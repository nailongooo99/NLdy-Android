package ink.pengfei.douyin.ui.compose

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
import androidx.compose.ui.unit.IntSize
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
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
