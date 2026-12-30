package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import ink.pengfei.douyin.ui.Ui

/** Fixed title above scrolling content; original progressive blur on full, safe fade on compat. */
class ProgressiveTopView(context: Context, private val label: String, source: View) : FrameLayout(context) {
    private var frame by mutableStateOf<ImageBitmap?>(null)
    private val capture = if (COUI_BLUR_INCLUDED) DockGlassBackdrop(context) { frame = it } else null
    init {
        isClickable = false
        isFocusable = false
        capture?.let {
            addView(it,LayoutParams(-1,-1))
            it.setSource(source,null)
            it.setActive(true)
        }
        addView(ComposeView(context).apply {
            id = View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val dark = Ui.dark()
                val colors = remember(dark) { if (dark) darkColorScheme() else lightColorScheme() }
                COUITheme(colors = colors) {
                    ProgressiveTopMaterial(frame) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color(Ui.BG).copy(alpha=.95f),
                                        Color(Ui.BG).copy(alpha=.76f),
                                        Color(Ui.BG).copy(alpha=0f)
                                    )
                                )
                            )
                        ) {
                            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=16.dp),
                                contentAlignment=Alignment.CenterStart) {
                                Text(label,style=androidx.compose.ui.text.TextStyle(
                                    color=Color(Ui.TEXT),fontSize=28.sp,
                                    fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold))
                            }
                        }
                    }
                }
            }
        },LayoutParams(-1,-1))
    }
}
