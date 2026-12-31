package ink.pengfei.douyin.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Native surface fallback for controls without a COUI backdrop provider.
 * Never fabricate a glass rim, gradient or screenshot. Full COUI shader composition
 * is owned by the flavor-specific material hosts; compat keeps the source's solid role.
 */
class GlassMaterial(context: Context, radiusDp: Float, dark: Boolean,
                    private val prominent: Boolean, video: Boolean) : Drawable() {
    companion object {
        const val COMPACT_RADIUS=CouiTokens.COMPACT_RADIUS
        const val REGULAR_RADIUS=CouiTokens.REGULAR_RADIUS
        const val SHEET_RADIUS=CouiTokens.SHEET_RADIUS
        const val CONTROL_HEIGHT=CouiTokens.CONTROL_HEIGHT
        const val NAV_HEIGHT=CouiTokens.NAV_HEIGHT
        const val PAGE_INSET=CouiTokens.PAGE_INSET
    }
    private val radius=CouiTokens.corner(radiusDp)*context.resources.displayMetrics.density
    private val palette=CouiTokens.palette(dark||video)
    private val panel=radiusDp==SHEET_RADIUS.toFloat()
    private val weight=if(panel) COUIRoundCorner.Large.Weight else COUIRoundCorner.UnspecifiedWeight
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val shape=Path()
    private val rect=RectF()
    private var drawAlpha=255
    private var filter:ColorFilter?=null

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        rect.set(bounds)
        couiContour(shape,rect,radius,weight)
    }

    private fun render(canvas:Canvas,color:Int) {
        paint.color=color
        paint.alpha=(Color.alpha(color)*drawAlpha/255f).roundToInt()
        paint.colorFilter=filter
        canvas.drawPath(shape,paint)
    }

    override fun draw(canvas:Canvas) {
        if (rect.isEmpty) return
        val disabled=state.any { it==-android.R.attr.state_enabled } ||
            state.isNotEmpty() && state.none { it==android.R.attr.state_enabled }
        val color=when {
            panel -> palette.elevatedBackground
            disabled && prominent -> palette.disabledPrimary
            disabled -> palette.disabledSecondary
            prominent -> palette.accent
            else -> palette.gray4
        }
        render(canvas,color)
        if (!disabled && state.any { it==android.R.attr.state_pressed }) render(canvas,palette.press)
    }

    override fun isStateful()=true
    override fun onStateChange(state:IntArray):Boolean { invalidateSelf();return true }
    override fun setAlpha(alpha:Int) { drawAlpha=alpha.coerceIn(0,255);invalidateSelf() }
    override fun getAlpha()=drawAlpha
    override fun setColorFilter(colorFilter:ColorFilter?) { filter=colorFilter;invalidateSelf() }
    @Suppress("DEPRECATION") override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun getOutline(outline:Outline) {
        if(!bounds.isEmpty) {
            outline.setRoundRect(bounds,min(radius,min(bounds.width(),bounds.height())/2f))
            outline.alpha=drawAlpha/255f
        }
    }
}
