package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import ink.pengfei.douyin.App
import ink.pengfei.douyin.ui.DockCapturePolicy
import ink.pengfei.douyin.ui.Ui
import java.util.Arrays
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Bridges the old View tree to a COUI LayerBackdrop. Only the page sibling is captured,
 * not the dock or private/system surfaces. Capture is throttled and stops offscreen.
 * A failed/unsupported capture yields the original COUI opaque fallback.
 */
internal class DockGlassBackdrop(
    context: Context,
    private val onFrame: (ImageBitmap?) -> Unit,
) : View(context) {
    private val lowRam = App.isLowRamDevice()
    private var source: View? = null
    private var liveSource: GlassDockView.LiveTextureSource? = null
    private var active = false
    private var observer: ViewTreeObserver? = null
    private var queued = false
    private var capturing = false
    private var lastCapture = 0L
    private var plan: DockCapturePolicy.Plan? = null
    private var buffer: Bitmap? = null
    private var texture: Bitmap? = null
    private var previous = IntArray(0)
    private var pixels = IntArray(0)
    private var hasFrame = false
    private val sourceLocation = IntArray(2)
    private val captureLocation = IntArray(2)
    private val textureLocation = IntArray(2)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val destination = RectF()

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        if (canSample()) scheduleCapture() else if (hasFrame) clearFrame()
        true
    }
    private val captureTask = Runnable {
        queued = false
        if (canSample()) {
            captureNow()
            if (liveSource != null) scheduleCapture()
        } else if (hasFrame) clearFrame()
    }
    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    fun setSource(page: View?, live: GlassDockView.LiveTextureSource?) {
        val changed = source !== page || (liveSource == null) != (live == null)
        source = page
        liveSource = live
        if (changed) clearFrame()
        scheduleCapture()
    }
    fun setActive(value: Boolean) {
        if (active == value) return
        active = value
        if (!value) clearFrame() else scheduleCapture()
    }
    private fun clearFrame() {
        removeCallbacks(captureTask)
        queued = false
        lastCapture = 0L
        hasFrame = false
        onFrame(null)
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        observer = viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
        scheduleCapture()
    }
    override fun onDetachedFromWindow() {
        observer?.takeIf { it.isAlive }?.removeOnPreDrawListener(preDraw)
        observer = null
        clearFrame()
        plan = null; buffer = null; texture = null
        previous = IntArray(0); pixels = IntArray(0)
        super.onDetachedFromWindow()
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        plan = null; buffer = null; texture = null
        clearFrame()
        scheduleCapture()
    }
    private fun canSample(): Boolean {
        val page = source ?: return false
        // Reject ancestors: drawing a page that contains this view can recursively capture it.
        var ancestor: android.view.ViewParent? = parent
        while (ancestor != null) {
            if ((ancestor as? View) === page) return false
            ancestor = ancestor.parent
        }
        return Build.VERSION.SDK_INT >= 33 && active && !capturing &&
            isAttachedToWindow && isShown && windowVisibility == VISIBLE &&
            width > 0 && height > 0 && page.isAttachedToWindow && page.isShown &&
            page.width > 0 && page.height > 0
    }
    private fun scheduleCapture() {
        if (queued || !canSample()) return
        val delay = max(0L,lastCapture + DockCapturePolicy.interval(liveSource != null,lowRam) -
            SystemClock.uptimeMillis())
        queued = true
        if (!postDelayed(captureTask,delay)) queued = false
    }
    private fun ensureBuffers(): DockCapturePolicy.Plan {
        plan?.let { return it }
        return DockCapturePolicy.Plan(width,height,lowRam).also {
            buffer = Bitmap.createBitmap(it.width,it.height,Bitmap.Config.ARGB_8888)
            previous = IntArray(it.width*it.height)
            pixels = IntArray(previous.size)
            plan = it
        }
    }
    private fun captureNow() {
        val page = source ?: return
        if (!canSample()) return
        capturing = true
        lastCapture = SystemClock.uptimeMillis()
        try {
            val p = ensureBuffers()
            val bitmap = buffer ?: return
            bitmap.eraseColor(if (liveSource != null) android.graphics.Color.BLACK else Ui.BG)
            getLocationInWindow(captureLocation)
            page.getLocationInWindow(sourceLocation)
            val canvas = Canvas(bitmap)
            val saved = canvas.save()
            canvas.scale(p.scaleX,p.scaleY)
            canvas.translate((sourceLocation[0]-captureLocation[0]).toFloat(),
                (sourceLocation[1]-captureLocation[1]).toFloat())
            var drewPage=false
            try {
                if (page !is android.view.TextureView) { page.draw(canvas); drewPage=true }
            } catch (_: RuntimeException) {
                // A hardware-only page may still have a readable TextureView.
                bitmap.eraseColor(if (liveSource != null) android.graphics.Color.BLACK else Ui.BG)
            } finally {
                canvas.restoreToCount(saved)
            }
            val drewVideo=drawLiveTexture(canvas,p)
            // A TextureView does not draw video pixels into a software Canvas.
            if (!drewPage && !drewVideo) {
                if (hasFrame) { hasFrame=false; onFrame(null) }
                return
            }
            bitmap.getPixels(pixels,0,p.width,0,0,p.width,p.height)
            if (hasFrame && Arrays.equals(pixels,previous)) return
            System.arraycopy(pixels,0,previous,0,pixels.size)
            // Immutable snapshot: never modify a bitmap retained by a GPU drawing layer.
            val immutable = bitmap.copy(Bitmap.Config.ARGB_8888,false) ?: run {
                if (hasFrame) { hasFrame=false; onFrame(null) }
                return
            }
            onFrame(immutable.asImageBitmap())
            hasFrame = true
        } catch (_: RuntimeException) {
            // Hardware-only images may be unavailable on the software capture canvas.
            if (hasFrame) { hasFrame = false; onFrame(null) }
        } finally {
            capturing = false
        }
    }
    private fun drawLiveTexture(canvas: Canvas,p: DockCapturePolicy.Plan): Boolean {
        val video = liveSource?.currentTexture() ?: return false
        if (!video.isAvailable || !video.isShown || video.alpha < .98f ||
            video.width <= 0 || video.height <= 0) return false
        video.getLocationInWindow(textureLocation)
        val x = (textureLocation[0]-captureLocation[0]).toFloat()
        val y = (textureLocation[1]-captureLocation[1]).toFloat()
        if (x+video.width<0 || x>width || y+video.height<0 || y>height) return false
        val limit = if (lowRam) 180f else 256f
        val scale = min(1f,limit/max(video.width,video.height))
        val w = max(1,(video.width*scale).roundToInt())
        val h = max(1,(video.height*scale).roundToInt())
        if (texture?.width != w || texture?.height != h)
            texture = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val target = texture ?: return false
        val image = try { video.getBitmap(target) } catch (_: RuntimeException) { null } ?: return false
        val saved = canvas.save()
        canvas.scale(p.scaleX,p.scaleY)
        destination.set(x,y,x+video.width,y+video.height)
        canvas.drawBitmap(image,null,destination,paint)
        canvas.restoreToCount(saved)
        return true
    }
}
