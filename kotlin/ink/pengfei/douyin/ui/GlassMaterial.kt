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
        const val COMPACT_RADIUS=GlasmioTokens.COMPACT_RADIUS
        const val REGULAR_RADIUS=GlasmioTokens.REGULAR_RADIUS
        const val SHEET_RADIUS=GlasmioTokens.SHEET_RADIUS
        const val CONTROL_HEIGHT=GlasmioTokens.CONTROL_HEIGHT
        const val NAV_HEIGHT=GlasmioTokens.NAV_HEIGHT
        const val PAGE_INSET=GlasmioTokens.PAGE_INSET
    }
    private val radius=Ui.dp(context,GlasmioTokens.corner(radiusDp)).toFloat()
    private val palette=GlasmioTokens.palette(dark)
    private val isLarge=radiusDp>=GlasmioTokens.SHEET_RADIUS && radiusDp<99f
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

    private fun baseColor()=GlasmioTokens.opaque(palette.container)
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
            pixels[y*8+x]=GlasmioTokens.attenuate(Color.rgb(cr/9,cg/9,cb/9),dark,isLarge)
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
        glasmioContour(path,rect,radius)
        val l=rect.left; val t=rect.top; val rr=rect.right; val bb=rect.bottom
        val base=baseColor()
        // Source regular-container alpha is the blend weight, not a second custom theme.
        val diffusion=Color.alpha(palette.container)/255f
        var top=mix(GlasmioTokens.attenuate(topTint,dark,isLarge),base,diffusion)
        var bottom=mix(GlasmioTokens.attenuate(bottomTint,dark,isLarge),base,diffusion)
        if(prominent) {
            // Semantic prominent tint, darkened only for white text contrast.
            val accent=GlasmioTokens.mix(palette.accent,Color.BLACK,.24f)
            val tint=Color.alpha(palette.prominentContainer)/255f
            top=mix(top,accent,tint); bottom=mix(bottom,accent,tint)
        }
        face=LinearGradient(l,t,rr,bb,intArrayOf(mix(top,Color.WHITE,if(dark) .07f else .17f),
            top,bottom,mix(bottom,Color.BLACK,if(dark) .12f else .04f)),
            floatArrayOf(0f,.22f,.73f,1f),Shader.TileMode.CLAMP)
        rim=LinearGradient(l,t,rr,bb,intArrayOf(palette.subtleStroke, palette.separator,
            palette.separator,palette.subtleStroke),floatArrayOf(0f,.38f,.70f,1f),Shader.TileMode.CLAMP)
        glint=LinearGradient(l,t,l,bb,intArrayOf(GlasmioTokens.withAlpha(Color.WHITE,if(dark) 18 else 42),
            Color.TRANSPARENT,Color.TRANSPARENT,GlasmioTokens.withAlpha(Color.WHITE,if(dark) 8 else 22)),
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
        paint.shader=f;paint.alpha=if(sample!=null) (drawAlpha*Color.alpha(palette.container)/255f).roundToInt() else drawAlpha
        canvas.drawPath(path,paint)
        paint.shader=glint;paint.alpha=drawAlpha;canvas.drawPath(path,paint)
        if(state.any { it==android.R.attr.state_pressed }) {
            paint.shader=null;paint.color=palette.restingLens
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
