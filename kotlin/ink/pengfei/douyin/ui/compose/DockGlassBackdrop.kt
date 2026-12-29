package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.TextureView
import android.view.View
import android.view.ViewTreeObserver
import ink.pengfei.douyin.App
import ink.pengfei.douyin.ui.DockGlassOptics
import ink.pengfei.douyin.ui.GlasmioTokens
import ink.pengfei.douyin.ui.Ui
import java.util.Arrays
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Separate sampled-content/overlay planes, like GlasmioBackdropHost.
 * Only the page sibling is captured; neither the dock nor the system window is
 * read back. Text and edge geometry remain full resolution. The reusable small
 * texture is blurred and spatially refracted by DockGlassOptics on every
 * changed sample. No extra window permission or capture service is used.
 */
internal class DockGlassBackdrop(context: Context) : View(context) {
    private val palette=Ui.palette()
    private val lowRam=App.isLowRamDevice()
    private val density=resources.displayMetrics.density
    private val plate=RectF()
    private val lens=RectF()
    private val zoom=RectF()
    private val textureRect=RectF()
    private val platePath=Path()
    private val lensPath=Path()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var rim:LinearGradient?=null
    private var shine:LinearGradient?=null
    private var lensRim:LinearGradient?=null
    private var source:View?=null
    private var liveSource:GlassDockView.LiveTextureSource?=null
    private var enabledSampling=true
    private var observer:ViewTreeObserver?=null
    private var queued=false
    private var capturing=false
    private var lastCapture=0L
    private var plan:DockGlassOptics.Plan?=null
    private var captureBitmap:Bitmap?=null
    private var opticalBitmap:Bitmap?=null
    private var textureBitmap:Bitmap?=null
    private var input=IntArray(0)
    private var previous=IntArray(0)
    private var temp=IntArray(0)
    private var filtered=IntArray(0)
    private var output=IntArray(0)
    private var hasSample=false
    private var lensLeft=0f
    private var lensWidth=0f
    private val sourceLocation=IntArray(2)
    private val dockLocation=IntArray(2)
    private val textureLocation=IntArray(2)

    private val preDraw=ViewTreeObserver.OnPreDrawListener {
        scheduleCapture()
        true
    }
    private val captureTask=Runnable {
        queued=false
        if(canSample()) {
            captureNow()
            // TextureView contents can change without invalidating ordinary sibling Views.
            // Poll only while this dock is visible on a live page.
            if(liveSource!=null) scheduleCapture()
        }
    }

    init {
        isClickable=false
        isFocusable=false
        importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setSource(page:View?, live:GlassDockView.LiveTextureSource?) {
        val changed=source!==page || (liveSource==null)!=(live==null)
        source=page
        liveSource=live
        if(changed) resetSample()
        scheduleCapture()
    }

    fun setActive(active:Boolean) {
        if(enabledSampling==active)return
        enabledSampling=active
        if(!active) resetSample() else scheduleCapture()
    }

    fun resetSample() {
        removeCallbacks(captureTask)
        queued=false
        lastCapture=0L
        hasSample=false
        textureBitmap=null
        invalidate()
    }

    fun setLensPosition(left:Float,w:Float) {
        if(abs(lensLeft-left)<.35f && abs(lensWidth-w)<.35f)return
        lensLeft=left
        lensWidth=w
        rebuildLens()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        observer=viewTreeObserver.also{it.addOnPreDrawListener(preDraw)}
        scheduleCapture()
    }

    override fun onDetachedFromWindow() {
        observer?.takeIf{it.isAlive}?.removeOnPreDrawListener(preDraw)
        observer=null
        removeCallbacks(captureTask)
        queued=false
        hasSample=false
        captureBitmap=null
        opticalBitmap=null
        textureBitmap=null
        plan=null
        input=IntArray(0);previous=IntArray(0);temp=IntArray(0);filtered=IntArray(0);output=IntArray(0)
        super.onDetachedFromWindow()
    }

    private fun canSample():Boolean {
        val page=source ?: return false
        return enabledSampling && !capturing && isAttachedToWindow && isShown &&
                windowVisibility==VISIBLE && width>0 && height>0 && page.isAttachedToWindow &&
                page.isShown && page.width>0 && page.height>0
    }

    private fun scheduleCapture() {
        if(queued || !canSample())return
        val interval=DockGlassOptics.interval(liveSource!=null,lowRam).toLong()
        val delay=max(0L,lastCapture+interval-SystemClock.uptimeMillis())
        queued=true
        if(!postDelayed(captureTask,delay))queued=false
    }

    private fun ensureBuffers():DockGlassOptics.Plan {
        val old=plan
        if(old!=null)return old
        val p=DockGlassOptics.Plan(width,height,density,lowRam)
        captureBitmap=Bitmap.createBitmap(p.sourceWidth,p.sourceHeight,Bitmap.Config.ARGB_8888)
        opticalBitmap=Bitmap.createBitmap(p.width,p.height,Bitmap.Config.ARGB_8888)
        input=IntArray(p.inputLength())
        previous=IntArray(p.inputLength())
        temp=IntArray(p.inputLength())
        filtered=IntArray(p.inputLength())
        output=IntArray(p.outputLength())
        plan=p
        return p
    }

    private fun captureNow() {
        val page=source ?: return
        if(!canSample())return
        capturing=true
        lastCapture=SystemClock.uptimeMillis()
        try {
            val p=ensureBuffers()
            val bitmap=captureBitmap ?: return
            bitmap.eraseColor(palette.groupedBackground)
            getLocationInWindow(dockLocation)
            page.getLocationInWindow(sourceLocation)
            val c=Canvas(bitmap)
            val save=c.save()
            // Map actual screen coordinates into a padded, reduced resolution capture.
            c.translate(p.pad.toFloat(),p.pad.toFloat())
            c.scale(p.scaleX,p.scaleY)
            c.translate((sourceLocation[0]-dockLocation[0]).toFloat(),
                (sourceLocation[1]-dockLocation[1]).toFloat())
            page.draw(c)
            c.restoreToCount(save)
            drawLiveTexture(c,p)
            bitmap.getPixels(input,0,p.sourceWidth,0,0,p.sourceWidth,p.sourceHeight)
            // The dock's own invalidation must not create a perpetual capture/render loop.
            if(hasSample && Arrays.equals(input,previous))return
            DockGlassOptics.render(p,input,temp,filtered,output,palette.dark)
            opticalBitmap?.setPixels(output,0,p.width,0,0,p.width,p.height)
            System.arraycopy(input,0,previous,0,input.size)
            hasSample=true
            postInvalidateOnAnimation()
        } catch (_:RuntimeException) {
            // e.g. hardware-only image on a software Canvas. Never leave an old tab's frame.
            if(hasSample) {hasSample=false;invalidate()}
        } finally {
            capturing=false
        }
    }

    /**
     * A software View.draw does not record TextureView's video. Sample only
     * the currently visible texture, at small size and a reduced cadence.
     * When the live decoder is unavailable the page/cover capture remains.
     */
    private fun drawLiveTexture(c:Canvas,p:DockGlassOptics.Plan) {
        val video=liveSource?.currentTexture() ?: return
        if(!video.isAvailable || !video.isShown || video.alpha<.98f || video.width<=0 || video.height<=0)return
        video.getLocationInWindow(textureLocation)
        val x=(textureLocation[0]-dockLocation[0]).toFloat()
        val y=(textureLocation[1]-dockLocation[1]).toFloat()
        val extraX=p.pad/p.scaleX
        val extraY=p.pad/p.scaleY
        if(x+video.width< -extraX || x>width+extraX || y+video.height< -extraY || y>height+extraY)return
        val maxSide=if(lowRam) 180f else 256f
        val scale=min(1f,maxSide/max(video.width,video.height))
        val w=max(1,(video.width*scale).roundToInt())
        val h=max(1,(video.height*scale).roundToInt())
        var small=textureBitmap
        if(small==null || small.width!=w || small.height!=h) {
            small=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            textureBitmap=small
        }
        // getBitmap may return null during a TextureView surface transition.
        val target=small ?: return
        val frame=try{ video.getBitmap(target) }catch (_:RuntimeException){null} ?: return
        val saved=c.save()
        c.translate(p.pad.toFloat(),p.pad.toFloat())
        c.scale(p.scaleX,p.scaleY)
        textureRect.set(x,y,x+video.width,y+video.height)
        paint.shader=null;paint.alpha=255;paint.style=Paint.Style.FILL
        c.drawBitmap(frame,null,textureRect,paint)
        c.restoreToCount(saved)
    }

    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        val edge=max(.6f,density*.40f)
        plate.set(edge,edge,w-edge,h-edge)
        platePath.reset()
        if(plate.width()>0 && plate.height()>0) {
            val r=min(plate.width(),plate.height())*.5f
            platePath.addRoundRect(plate,r,r,Path.Direction.CW)
            // Source-derived full-resolution key/fill edge, kept separate from the blurred plane.
            rim=LinearGradient(0f,plate.top,0f,plate.bottom,
                intArrayOf(GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 142 else 235),
                    GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 25 else 115),
                    GlasmioTokens.withAlpha(Color.BLACK,if(palette.dark) 46 else 42),
                    GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 95 else 200)),
                floatArrayOf(0f,.35f,.70f,1f),Shader.TileMode.CLAMP)
            shine=LinearGradient(0f,plate.top,0f,plate.bottom,
                intArrayOf(GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 32 else 74),
                    Color.TRANSPARENT,Color.TRANSPARENT,
                    GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 18 else 36)),
                floatArrayOf(0f,.20f,.78f,1f),Shader.TileMode.CLAMP)
        } else {rim=null;shine=null}
        plan=null;captureBitmap=null;opticalBitmap=null;textureBitmap=null
        resetSample()
        rebuildLens()
        scheduleCapture()
    }

    private fun rebuildLens() {
        val inset=GlasmioTokens.NAV_LENS_INSET*density
        lens.set(lensLeft+.45f*density,inset,lensLeft+lensWidth-.45f*density,height-inset)
        lensPath.reset()
        if(lens.width()<=0 || lens.height()<=0) {lensRim=null;return}
        val r=min(lens.width(),lens.height())*.5f
        lensPath.addRoundRect(lens,r,r,Path.Direction.CW)
        lensRim=LinearGradient(0f,lens.top,0f,lens.bottom,
            intArrayOf(GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 130 else 240),
                GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 24 else 105),
                GlasmioTokens.withAlpha(Color.BLACK,if(palette.dark) 36 else 30),
                GlasmioTokens.withAlpha(Color.WHITE,if(palette.dark) 90 else 190)),
            floatArrayOf(0f,.38f,.72f,1f),Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        if(plate.isEmpty)return
        val frame=opticalBitmap?.takeIf{hasSample}
        val save=canvas.save()
        canvas.clipPath(platePath)
        paint.style=Paint.Style.FILL;paint.shader=null;paint.alpha=255
        if(frame!=null) {
            canvas.drawBitmap(frame,null,plate,paint)
        } else {
            // A transparent fallback: underlying view still shows through, even before first sample.
            paint.color=palette.container
            canvas.drawPath(platePath,paint)
        }
        paint.shader=shine;paint.alpha=255
        canvas.drawPath(platePath,paint)
        paint.shader=null
        if(!lens.isEmpty) {
            val sub=canvas.save()
            canvas.clipPath(lensPath)
            if(frame!=null) {
                // Separate lens, sampling/magnifying the existing material while foreground stays sharp.
                val magnification=1.10f
                val cx=lens.centerX();val cy=lens.centerY()
                zoom.set(cx+(plate.left-cx)*magnification,cy+(plate.top-cy)*magnification,
                    cx+(plate.right-cx)*magnification,cy+(plate.bottom-cy)*magnification)
                paint.alpha=255;canvas.drawBitmap(frame,null,zoom,paint)
            }
            paint.color=palette.restingLens
            canvas.drawPath(lensPath,paint)
            canvas.restoreToCount(sub)
            paint.style=Paint.Style.STROKE;paint.strokeWidth=max(.7f,density*.65f)
            paint.shader=lensRim;paint.alpha=255
            canvas.drawPath(lensPath,paint)
        }
        canvas.restoreToCount(save)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=max(.7f,density*.8f)
        paint.shader=rim;paint.alpha=255
        canvas.drawPath(platePath,paint)
        paint.shader=null;paint.style=Paint.Style.FILL
    }
}
