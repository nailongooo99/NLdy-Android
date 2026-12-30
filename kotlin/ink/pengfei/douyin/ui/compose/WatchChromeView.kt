package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ink.pengfei.douyin.ui.GlassMaterial
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.ui.CouiTokens
import kotlin.math.max

/**
 * Kotlin / Compose watch UI. Player state is received as immutable display
 * values, not owned by Compose. Only the two small controls consume touch.
 * Native GlassMaterial retains low-frequency sampled face and rim.
 */
class WatchChromeView(context: Context, private val actions: Actions) : FrameLayout(context) {
    interface Actions {
        fun profile()
        fun like()
        fun details()
        fun tools()
        fun exitClean()
        fun togglePlay()
        fun chooseSpeed()
        fun beginSeek(): Boolean
        fun previewSeek(progress: Int)
        fun finishSeek(progress: Int, cancelled: Boolean)
    }
    private data class Post(val id: String = "", val author: String = "", val meta: String = "",
                            val avatar: String = "", val liked: Boolean = false, val likes: Long = 0)
    private var post by mutableStateOf(Post())
    private var clean by mutableStateOf(false)
    private var paused by mutableStateOf(false)
    private var clock by mutableStateOf("0:00")
    private var totalClock by mutableStateOf("")
    private var speed by mutableStateOf("1×")
    private var transient by mutableStateOf("")
    private var enabledChrome = false
    private var currentProgress = 0
    private val barGlass: GlassMaterial = Ui.glass(context, 100f, true, false)
    private val toolsGlass: GlassMaterial = Ui.glass(context, 26f, true, false)
    private val bar = ScrubFrame(context)
    private val tools = FrameLayout(context)

    init {
        clipChildren = false
        clipToPadding = false
        isClickable = false
        isFocusable = false
        bar.background = barGlass
        tools.background = toolsGlass
        val barComposition = ComposeView(context).apply {
            id = View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { CouiVideoTheme { BarContent() } }
        }
        val toolComposition = ComposeView(context).apply {
            id = View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { CouiVideoTheme { ToolContent() } }
        }
        bar.addView(barComposition, LayoutParams(-1,-1))
        tools.addView(toolComposition, LayoutParams(-1,-1))
        addView(bar, LayoutParams(1,1,Gravity.BOTTOM or Gravity.START))
        addView(tools, LayoutParams(1,1,Gravity.BOTTOM or Gravity.END))
        visibility = GONE
    }

    fun bind(id: String, author: String, meta: String, avatar: String, liked: Boolean, likes: Long) {
        if (post.id != id) {
            transient = ""
            currentProgress = 0
            bar.cancelGesture()
            barGlass.resetSample()
            toolsGlass.resetSample()
        }
        post = Post(id, author, meta, avatar, liked, likes)
    }
    fun setLiked(liked: Boolean, count: Long) { post = post.copy(liked = liked, likes = count) }
    fun updateClock(position: Long, duration: Long, label: String) {
        currentProgress = if (duration > 0) ((position.coerceIn(0, duration).toDouble() / duration)*1000).toInt() else 0
        if (!bar.isScrubbing) { clock = label; totalClock = if(duration > 0) formatClock(duration) else ""; bar.invalidate() }
    }
    private fun formatClock(ms: Long): String {
        val sec = ms.coerceAtLeast(0L)/1000L
        return if(sec >= 3600) "%d:%02d:%02d".format(java.util.Locale.ROOT,sec/3600,sec/60%60,sec%60)
            else "%d:%02d".format(java.util.Locale.ROOT,sec/60,sec%60)
    }
    fun updatePlayback(isPaused: Boolean, speedLabel: String) { paused = isPaused; speed = speedLabel }
    fun showTransient(label: String) { transient = label }
    fun clearTransient() { transient = "" }
    fun cancelPlaybackGesture() { bar.cancelGesture(); transient = "" }
    fun resetSample() { barGlass.resetSample(); toolsGlass.resetSample() }
    fun setBackdrop(frame: Bitmap, bottomTint: Int, railTint: Int) {
        if (!enabledChrome || visibility != VISIBLE) return
        barGlass.setBackdrop(bottomTint, railTint)
        toolsGlass.setBackdrop(railTint, bottomTint)
        barGlass.setFrameSample(frame, .04f, .78f, .82f, .99f)
        if (!clean) toolsGlass.setFrameSample(frame, .82f, .65f, .99f, .99f)
    }
    fun setPresentation(show: Boolean, clear: Boolean) {
        if (!show) cancelPlaybackGesture()
        enabledChrome = show
        val changed = clean != clear
        clean = clear
        tools.visibility = if (show && !clear) VISIBLE else GONE
        visibility = if (show) VISIBLE else GONE
        if (changed || show) layoutControls(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w,h,oldw,oldh); layoutControls(w,h)
    }
    private fun layoutControls(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val dm = resources.displayMetrics
        val g = WatchPolicy.geometry(w,h,dm.density,resources.configuration.fontScale,clean)
        val toolWidth = Ui.dp(context,54f)
        val bottom = g.margin
        val centered = clean || w >= Ui.dp(context,700f)
        val barGravity = Gravity.BOTTOM or (if (centered) Gravity.CENTER_HORIZONTAL else Gravity.START)
        val bp = LayoutParams(g.barWidth,g.barHeight,barGravity).apply {
            bottomMargin = bottom
            if (!centered) marginStart = g.margin
        }
        val tp = LayoutParams(toolWidth,g.toolHeight,Gravity.BOTTOM or Gravity.END).apply {
            marginEnd = g.margin
            bottomMargin = if (g.stackTools) bottom + g.barHeight + Ui.dp(context,8f) else bottom
        }
        val oldB = bar.layoutParams as LayoutParams
        if (oldB.width != bp.width || oldB.height != bp.height || oldB.gravity != bp.gravity ||
            oldB.bottomMargin != bp.bottomMargin || oldB.marginStart != bp.marginStart) bar.layoutParams = bp
        val oldT = tools.layoutParams as LayoutParams
        if (oldT.width != tp.width || oldT.height != tp.height || oldT.bottomMargin != tp.bottomMargin ||
            oldT.marginEnd != tp.marginEnd) tools.layoutParams = tp
    }

    private fun accessibilitySeek(delta: Int): Boolean {
        if(!actions.beginSeek()) return false
        val next=(currentProgress+delta).coerceIn(0,1000)
        actions.previewSeek(next)
        actions.finishSeek(next,false)
        return true
    }

    @Composable private fun BarContent() {
        if (transient.isNotBlank()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassText(transient, 17, bold = true)
            }
        } else if (clean) {
            Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionKey(IconView.CLOSE, "退出清屏", onClick = actions::exitClean)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.Center) {
                    GlassText(clock,14,bold=true)
                    if(totalClock.isNotBlank()) GlassText("/$totalClock",10,Color(Ui.VIDEO_MUTED))
                }
                ActionKey(if (paused) IconView.PLAY else IconView.PAUSE, if (paused) "继续播放" else "暂停", onClick = actions::togglePlay)
                Box(Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp)
                    .clickable(role=Role.Button, onClick=actions::chooseSpeed)
                    .semantics { contentDescription = "播放倍速 $speed" }, contentAlignment=Alignment.Center) {
                    GlassText(speed,13,bold=true)
                }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(post.avatar, post.author, onClick = actions::profile)
                Column(Modifier.weight(1f).fillMaxHeight()
                    .clickable(role = Role.Button, onClick = actions::details)
                    .semantics { contentDescription = "作品详情，${post.author}" },
                    verticalArrangement = Arrangement.Center) {
                    GlassText(post.author.ifBlank { "作品" }, 15, bold = true)
                    if (post.meta.isNotBlank()) GlassText(post.meta, 11, Color(Ui.VIDEO_MUTED))
                }
                Column(Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp,max = 78.dp)
                    .clickable(role = Role.Button, onClick = if(speed != "1×") actions::chooseSpeed else actions::details)
                    .semantics {
                        contentDescription = "播放进度 $clock / $totalClock，横向拖动定位，点击${if(speed != "1×") "倍速" else "详情"}"
                        customActions = listOf(CustomAccessibilityAction("前进百分之五") { accessibilitySeek(50) },
                            CustomAccessibilityAction("后退百分之五") { accessibilitySeek(-50) })
                    },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    GlassText(clock, 12, bold = true)
                    if (paused) GlassText("暂停",10,Color(Ui.VIDEO_MUTED))
                    else if (speed != "1×") GlassText(speed,10,Color(Ui.VIDEO_MUTED))
                    else if(totalClock.isNotBlank()) GlassText("/$totalClock",10,Color(Ui.VIDEO_MUTED))
                }
                ActionKey(IconView.HEART, (if (post.liked) "已点赞，" else "点赞，") + Ui.count(post.likes),
                    if (post.liked) Ui.VIDEO_ACCENT else 0xFFFFFFFF.toInt(), post.liked, onClick = actions::like)
            }
        }
    }

    @Composable private fun ToolContent() {
        Column(Modifier.fillMaxSize().padding(vertical=4.dp),
            horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.SpaceEvenly) {
            Column(Modifier.weight(1f).fillMaxWidth().clickable(role=Role.Button,onClick=actions::tools)
                .semantics { contentDescription = "工具与导航" }, horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                GlassIcon(IconView.SLIDERS,0xFFFFFFFF.toInt())
                GlassText("工具",10)
            }
            Box(Modifier.height(1.dp).fillMaxWidth(.5f).background(Color(Ui.VIDEO_SEPARATOR)))
            Column(Modifier.weight(1f).fillMaxWidth().clickable(role=Role.Button,onClick=actions::details)
                .semantics { contentDescription = "作品详情与评论" }, horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                GlassIcon(IconView.COMMENT,0xFFFFFFFF.toInt())
                GlassText("详情",10)
            }
        }
    }

    /** A native parent intercepts only intentional pill drags, keeping clicks in Compose. */
    private inner class ScrubFrame(c: Context) : FrameLayout(c) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val clip = Path()
        private val rect = RectF()
        private val slop = max(ViewConfiguration.get(c).scaledTouchSlop.toFloat(), Ui.dp(c,8f).toFloat())
        private var startX=0f; private var startY=0f
        private var startProgress=0; private var dragProgress=0
        private var mode=WatchPolicy.Axis.UNDECIDED
        private var invalid=false
        var isScrubbing=false
            private set
        init { setWillNotDraw(false); isClickable=true }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val progress=if(isScrubbing) dragProgress else currentProgress
            if(progress <= 0 || width <= 0 || height <= 0) return
            rect.set(1f,1f,width-1f,height-1f)
            clip.reset(); clip.addRoundRect(rect,height/2f,height/2f,Path.Direction.CW)
            val s=canvas.save()
            canvas.clipPath(clip)
            paint.color=if(isScrubbing) Ui.alpha(Ui.VIDEO_TEXT,80) else Ui.VIDEO_FILL
            canvas.drawRect(0f,0f,width*progress/1000f,height.toFloat(),paint)
            canvas.restoreToCount(s)
        }
        override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            // Keep the outer feed out of pill gestures, but allow this parent to classify a drag.
            parent?.requestDisallowInterceptTouchEvent(disallowIntercept || mode != WatchPolicy.Axis.UNDECIDED)
        }
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if(event.actionMasked == MotionEvent.ACTION_DOWN) {
                invalid=false
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
                val cancel=MotionEvent.obtain(event).apply { action=MotionEvent.ACTION_CANCEL }
                super.dispatchTouchEvent(cancel); cancel.recycle()
                invalid=true; cancelGesture()
                return true
            }
            if (invalid && event.actionMasked != MotionEvent.ACTION_DOWN) {
                if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL)
                    parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            return try { super.dispatchTouchEvent(event) } finally {
                if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL)
                    parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startX=e.x; startY=e.y; startProgress=currentProgress
                    dragProgress=startProgress; mode=WatchPolicy.Axis.UNDECIDED; invalid=false; return false }
                MotionEvent.ACTION_POINTER_DOWN -> { invalid=true; cancelGesture(); return true }
                MotionEvent.ACTION_MOVE -> {
                    if(invalid) return true
                    considerMove(e)
                    return mode!=WatchPolicy.Axis.UNDECIDED
                }
                MotionEvent.ACTION_CANCEL -> cancelGesture()
            }
            return false
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> return true
                MotionEvent.ACTION_MOVE -> if(!invalid) {
                    considerMove(e)
                    if(isScrubbing) preview(e.x)
                }
                MotionEvent.ACTION_POINTER_DOWN -> { invalid=true; cancelGesture() }
                MotionEvent.ACTION_UP -> {
                    if(isScrubbing) {
                        preview(e.x); val p=dragProgress; isScrubbing=false
                        actions.finishSeek(p,invalid); invalidate()
                    } else if(!clean && WatchPolicy.shouldOpenDetail(e.y-startY,Ui.dp(context,24f).toFloat(),mode,invalid)) {
                        actions.details()
                    } else if(!invalid && mode==WatchPolicy.Axis.UNDECIDED) performClick()
                    mode=WatchPolicy.Axis.UNDECIDED
                }
                MotionEvent.ACTION_CANCEL -> cancelGesture()
            }
            return true
        }
        override fun performClick(): Boolean {
            super.performClick()
            if(!clean) actions.details()
            return true
        }
        private fun considerMove(e: MotionEvent) {
            if(invalid || mode!=WatchPolicy.Axis.UNDECIDED) return
            mode=WatchPolicy.axis(e.x-startX,e.y-startY,slop)
            if(mode==WatchPolicy.Axis.HORIZONTAL) {
                isScrubbing=actions.beginSeek()
                if(isScrubbing) preview(e.x) else invalid=true
            }
        }
        private fun preview(x: Float) {
            dragProgress=WatchPolicy.relativeProgress(startProgress,x-startX,width)
            actions.previewSeek(dragProgress); invalidate()
        }
        fun cancelGesture() {
            if(isScrubbing) { isScrubbing=false; actions.finishSeek(dragProgress,true) }
            invalid=true; mode=WatchPolicy.Axis.UNDECIDED
            invalidate()
        }
    }
}
