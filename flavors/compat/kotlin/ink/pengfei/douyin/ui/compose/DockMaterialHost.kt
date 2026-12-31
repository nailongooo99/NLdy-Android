package ink.pengfei.douyin.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop

internal const val COUI_BLUR_INCLUDED = false

/** API 23+ compatibility: COUI's own opaque fallback, no coui-blur dependency. */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun DockMaterialHost(frame: ImageBitmap?, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(
            LocalCOUIMaterialEffectEnabled provides true,
            LocalMaterialBackdrop provides null,
            content = content,
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun ProgressiveTopMaterial(frame: ImageBitmap?, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) { content() }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun ToolPopupMaterial(frame: ImageBitmap?, shape: Shape, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(ink.pengfei.douyin.ui.CouiTokens.DARK.elevatedBackground),shape)) { content() }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun WatchPillMaterial(frame: ImageBitmap?, shape: Shape, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(ink.pengfei.douyin.ui.CouiTokens.DARK.container),shape)) { content() }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun NativePanelMaterial(frame: ImageBitmap?, shape: Shape, sheet: Boolean) {
    Box(Modifier.fillMaxSize().background(Color(ink.pengfei.douyin.ui.CouiTokens.DARK.elevatedBackground),shape))
}
