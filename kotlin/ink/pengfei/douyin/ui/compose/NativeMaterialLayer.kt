package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner
import ink.pengfei.douyin.ui.CouiSolidDrawable
import ink.pengfei.douyin.ui.CouiTokens

/** Background only; the existing View controls keep their listeners, IME and focus.
 * Full renders the COUI upstream shader, compat draws the exact solid surface role.
 * Source must be a sibling or a separate media texture, never the overlay's parent.
 */
class NativeMaterialLayer(context: Context, sheet: Boolean) : FrameLayout(context) {
    private var frame by mutableStateOf<ImageBitmap?>(null)
    private val capture = if (COUI_BLUR_INCLUDED) DockGlassBackdrop(context) { frame=it } else null
    init {
        isClickable=false
        isFocusable=false
        importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val radius=if(sheet) CouiTokens.DIALOG_RADIUS else 100
        val weight=if(sheet) COUIRoundCorner.Large.Weight else COUIRoundCorner.CapsuleWeight
        background=CouiSolidDrawable(context,CouiTokens.DARK.elevatedBackground,radius.toFloat(),0,0f,weight)
        capture?.let {
            addView(it,LayoutParams(-1,-1))
            addView(ComposeView(context).apply {
                id=View.generateViewId()
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setContent {
                    CouiVideoTheme {
                        NativePanelMaterial(frame,SquircleShape(radius.dp,weight),sheet)
                    }
                }
            },LayoutParams(-1,-1))
        }
    }
    fun setBackdropSource(view:View?,live:GlassDockView.LiveTextureSource?) {
        capture?.setSource(view,live)
        capture?.setActive(view!=null)
    }
}
