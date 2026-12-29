package ink.pengfei.douyin.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Kotlin material layer used by the entire app, including legacy Java pages.
 * Glasmio semantic geometry and layered light guide the rendering; this is
 * NLdy's bounded, sampled Android renderer, not a copy of the Compose optical engine.
 */
class GlassMaterial(context: Context, radiusDp: Float, private val dark: Boolean,
                    private val prominent: Boolean, private val video: Boolean) : Drawable() {
    companion object {
        const val COMPACT_RADIUS=16
        const val REGULAR_RADIUS=26
        const val SHEET_RADIUS=38
        const val CONTROL_HEIGHT=48
        const val NAV_HEIGHT=64
        const val PAGE_INSET=16
    }
    private val radius=Ui.dp(context,radiusDp).toFloat()
    private val edge=maxOf(1f,context.resources.displayMetrics.density*.65f)
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val path=Path()
    private val rect=RectF()
    private var face:Shader?=null
    private var rim:Shader?=null
    private var glint:Shader?=null
    private var topTint=baseColor()
    private var bottomTint=baseColor()
    private var drawAlpha=255
    private var filter:ColorFilter?=null
    private var softSample:Bitmap?=null

    private fun baseColor()=if(dark) 0xFF1C1C1E.toInt() else 0xFFF2F2F6.toInt()
    fun setBackdrop(top:Int,bottom:Int) {
        if(top==topTint && bottom==bottomTint) return
        topTint=top; bottomTint=bottom
        rebuild(bounds)
        invalidateSelf()
    }
    fun resetSample() {
        softSample=null
        setBackdrop(baseColor(),baseColor())
        invalidateSelf()
    }

    /** Copy an 8×8 prefiltered, brightness-limited sample, never retain a video frame. */
    fun setFrameSample(frame:Bitmap?,l:Float,t:Float,r:Float,b:Float) {
        if(frame==null || frame.isRecycled || !video) return
        val pixels=IntArray(64)
        for(y in 0 until 8) for(x in 0 until 8) {
            val sx=GlassPolicy.pixel(l+(r-l)*(x+.5f)/8f,frame.width)
            val sy=GlassPolicy.pixel(t+(b-t)*(y+.5f)/8f,frame.height)
            var cr=0; var cg=0; var cb=0
            for(dy in -1..1) for(dx in -1..1) {
                val color=frame.getPixel((sx+dx).coerceIn(0,frame.width-1),(sy+dy).coerceIn(0,frame.height-1))
                cr+=Color.red(color);cg+=Color.green(color);cb+=Color.blue(color)
            }
            pixels[y*8+x]=Color.rgb(cr/18,cg/18,cb/18)
        }
        softSample=Bitmap.createBitmap(pixels,8,8,Bitmap.Config.ARGB_8888)
        invalidateSelf()
    }
    private fun mix(a:Int,b:Int,t:Float)=Color.rgb(GlassPolicy.blendChannel(Color.red(a),Color.red(b),t),
        GlassPolicy.blendChannel(Color.green(a),Color.green(b),t),GlassPolicy.blendChannel(Color.blue(a),Color.blue(b),t))

    override fun onBoundsChange(bounds: Rect) { super.onBoundsChange(bounds); rebuild(bounds) }
    private fun rebuild(bounds:Rect) {
        rect.set(bounds.left+edge,bounds.top+edge,bounds.right-edge,bounds.bottom-edge)
        path.reset()
        if(rect.width()<=0f || rect.height()<=0f) { face=null;rim=null;glint=null;return }
        val r=min(radius,min(rect.width(),rect.height())/2f)
        val l=rect.left; val t=rect.top; val rr=rect.right; val bb=rect.bottom
        val k=r*.68f
        path.moveTo(l+r,t);path.lineTo(rr-r,t);path.cubicTo(rr-r+k,t,rr,t+r-k,rr,t+r)
        path.lineTo(rr,bb-r);path.cubicTo(rr,bb-r+k,rr-r+k,bb,rr-r,bb)
        path.lineTo(l+r,bb);path.cubicTo(l+r-k,bb,l,bb-r+k,l,bb-r)
        path.lineTo(l,t+r);path.cubicTo(l,t+r-k,l+r-k,t,l+r,t);path.close()
        val base=if(dark) 0xFF1C1C1E.toInt() else 0xFFF8F8FA.toInt()
        val diffusion=if(dark) .72f else .78f
        var top=mix(topTint,base,diffusion);var bottom=mix(bottomTint,base,diffusion)
        if(prominent) {
            val accent=if(dark) Color.WHITE else 0xFFD1D1D6.toInt()
            top=mix(top,accent,if(dark) .24f else .45f)
            bottom=mix(bottom,accent,if(dark) .17f else .32f)
        }
        face=LinearGradient(l,t,rr,bb,intArrayOf(mix(top,Color.WHITE,if(dark) .10f else .40f),
            top,bottom,mix(bottom,Color.BLACK,if(dark) .23f else .05f)),
            floatArrayOf(0f,.22f,.73f,1f),Shader.TileMode.CLAMP)
        rim=LinearGradient(l,t,rr,bb,intArrayOf(if(dark) 0xA8FFFFFF.toInt() else Color.WHITE,
            if(dark) 0x20FFFFFF else 0x809999AA.toInt(),if(dark) 0x38FFFFFF else 0x40BBBBCC,
            if(dark) 0x78FFFFFF else 0xE6FFFFFF.toInt()),floatArrayOf(0f,.38f,.70f,1f),Shader.TileMode.CLAMP)
        glint=LinearGradient(l,t,l,bb,intArrayOf(if(dark) 0x40FFFFFF else 0x9FFFFFFF.toInt(),0x00FFFFFF,
            0x00FFFFFF,if(dark) 0x1CFFFFFF else 0x50FFFFFF),
            floatArrayOf(0f,.17f,.83f,1f),Shader.TileMode.CLAMP)
    }
    override fun draw(canvas:Canvas) {
        val f=face?:return
        paint.colorFilter=filter;paint.style=Paint.Style.FILL
        val sample=softSample
        if(sample!=null && !sample.isRecycled) {
            val save=canvas.save();canvas.clipPath(path)
            paint.shader=null;paint.isFilterBitmap=true;paint.alpha=drawAlpha
            canvas.drawBitmap(sample,null,rect,paint);canvas.restoreToCount(save)
        }
        paint.shader=f;paint.alpha=if(sample!=null) (drawAlpha*.79f).roundToInt() else drawAlpha
        canvas.drawPath(path,paint)
        paint.shader=glint;paint.alpha=drawAlpha;canvas.drawPath(path,paint)
        if(state.any { it==android.R.attr.state_pressed }) {
            paint.shader=null;paint.color=if(dark) 0x26FFFFFF else 0x16000000
            paint.alpha=(Color.alpha(paint.color)*drawAlpha/255f).roundToInt()
            canvas.drawPath(path,paint)
        }
        paint.style=Paint.Style.STROKE;paint.strokeWidth=edge;paint.shader=rim;paint.alpha=drawAlpha
        canvas.drawPath(path,paint)
        paint.shader=null;paint.style=Paint.Style.FILL
    }
    override fun isStateful()=true
    override fun onStateChange(state:IntArray):Boolean { invalidateSelf();return true }
    override fun setAlpha(alpha:Int) { drawAlpha=alpha.coerceIn(0,255);invalidateSelf() }
    override fun getAlpha()=drawAlpha
    override fun setColorFilter(colorFilter:ColorFilter?) { filter=colorFilter;invalidateSelf() }
    @Suppress("DEPRECATION")
    override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun getOutline(outline:Outline) {
        if(!bounds.isEmpty) { outline.setRoundRect(bounds,min(radius,min(bounds.width(),bounds.height())/2f))
            outline.alpha=drawAlpha/255f }
    }
}
