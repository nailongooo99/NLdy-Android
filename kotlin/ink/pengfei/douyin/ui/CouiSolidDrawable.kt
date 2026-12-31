package ink.pengfei.douyin.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import kotlin.math.min
import kotlin.math.roundToInt

import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.geometry.Rect as ComposeRect
import io.github.suqi8.coui.kmp.squircle.addSquircleRect
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner

/** Draw the upstream COUI squircle contour in Android Canvas coordinates. */
@JvmOverloads
fun couiContour(path: Path, rect: RectF, radius: Float, weight: Float = COUIRoundCorner.UnspecifiedWeight) {
    path.reset()
    if (rect.width() <= 0f || rect.height() <= 0f) return
    path.asComposePath().addSquircleRect(
        rect = ComposeRect(rect.left, rect.top, rect.right, rect.bottom),
        cornerRadius = radius,
        weight = weight,
    )
}

class CouiSolidDrawable @JvmOverloads constructor(context:Context, private val fill:Int, radiusDp:Float,
                          private val stroke:Int, strokeDp:Float,
                          private val weight:Float=COUIRoundCorner.UnspecifiedWeight):Drawable() {
    private val radius=radiusDp*context.resources.displayMetrics.density
    private val width=strokeDp.coerceAtLeast(0f)*context.resources.displayMetrics.density
    private val path=Path()
    private val rect=RectF()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var drawableAlpha=255
    private var colorFilterValue:ColorFilter?=null
    override fun onBoundsChange(bounds:Rect) {
        super.onBoundsChange(bounds)
        val inset=width/2f
        rect.set(bounds.left+inset,bounds.top+inset,bounds.right-inset,bounds.bottom-inset)
        couiContour(path,rect,radius,weight)
    }
    private fun color(value:Int) {
        paint.color=value
        paint.alpha=(Color.alpha(value)*drawableAlpha/255f).roundToInt()
    }
    override fun draw(canvas:Canvas) {
        if(rect.width()<=0 || rect.height()<=0) return
        paint.colorFilter=colorFilterValue
        paint.style=Paint.Style.FILL; color(fill)
        canvas.drawPath(path,paint)
        if(width>0f && Color.alpha(stroke)>0) {
            paint.style=Paint.Style.STROKE; paint.strokeWidth=width; color(stroke)
            canvas.drawPath(path,paint)
        }
    }
    override fun setAlpha(alpha:Int) { drawableAlpha=alpha.coerceIn(0,255);invalidateSelf() }
    override fun getAlpha()=drawableAlpha
    override fun setColorFilter(colorFilter:ColorFilter?) {colorFilterValue=colorFilter;invalidateSelf()}
    @Suppress("DEPRECATION") override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun getOutline(outline:Outline) {
        if(!bounds.isEmpty) outline.setRoundRect(bounds,min(radius,min(bounds.width(),bounds.height())/2f))
    }
}
