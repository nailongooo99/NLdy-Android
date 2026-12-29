package ink.pengfei.douyin.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import kotlin.math.min
import kotlin.math.roundToInt

/** Shared continuous corner/capsule adapter for the Glasmio shape family on API 23+. */
fun glasmioContour(path: Path, rect: RectF, radius: Float) {
    path.reset()
    if(rect.width()<=0f || rect.height()<=0f) return
    val r=radius.coerceIn(0f,min(rect.width(),rect.height())/2f)
    if(r>=min(rect.width(),rect.height())/2f) {
        path.addRoundRect(rect,r,r,Path.Direction.CW)
        return
    }
    val l=rect.left; val t=rect.top; val rr=rect.right; val b=rect.bottom
    // Portable continuous-curvature approximation; the original Glasmio uses Capsule.
    val k=r*.68f
    path.moveTo(l+r,t);path.lineTo(rr-r,t);path.cubicTo(rr-r+k,t,rr,t+r-k,rr,t+r)
    path.lineTo(rr,b-r);path.cubicTo(rr,b-r+k,rr-r+k,b,rr-r,b)
    path.lineTo(l+r,b);path.cubicTo(l+r-k,b,l,b-r+k,l,b-r)
    path.lineTo(l,t+r);path.cubicTo(l,t+r-k,l+r-k,t,l+r,t);path.close()
}

class GlasmioSolidDrawable(context:Context, private val fill:Int, radiusDp:Float,
                          private val stroke:Int, strokeDp:Float):Drawable() {
    private val radius=Ui.dp(context,radiusDp).toFloat()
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
        glasmioContour(path,rect,radius)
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
