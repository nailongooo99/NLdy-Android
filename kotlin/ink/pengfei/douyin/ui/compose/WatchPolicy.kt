package ink.pengfei.douyin.ui.compose

import kotlin.math.abs
import kotlin.math.roundToInt

/** Shared deterministic policy: no Android classes and no player ownership. */
object WatchPolicy {
    enum class Axis { UNDECIDED, HORIZONTAL, VERTICAL }
    @JvmStatic fun axis(dx: Float, dy: Float, slop: Float): Axis {
        if (maxOf(abs(dx), abs(dy)) < slop.coerceAtLeast(1f)) return Axis.UNDECIDED
        return if (abs(dx) >= abs(dy)) Axis.HORIZONTAL else Axis.VERTICAL
    }
    @JvmStatic fun relativeProgress(start: Int, dx: Float, width: Int): Int {
        if (width <= 0 || !dx.isFinite()) return start.coerceIn(0, 1000)
        return (start + dx / width * 1000f).roundToInt().coerceIn(0, 1000)
    }
    @JvmStatic fun shouldOpenDetail(dy: Float, threshold: Float, axis: Axis, cancelled: Boolean): Boolean =
        !cancelled && axis == Axis.VERTICAL && dy < -threshold.coerceAtLeast(1f)

    @JvmStatic fun shouldLockSpeed(dx: Float, dy: Float, threshold: Float): Boolean =
        ink.pengfei.douyin.ui.PlaybackGesture.speedIntent(dx,dy,threshold) ==
            ink.pengfei.douyin.ui.PlaybackGesture.SpeedIntent.LOCK

    data class DockGeometry(val barWidth: Int, val barHeight: Int, val toolHeight: Int,
                            val margin: Int, val stackTools: Boolean)
    /** All arguments/outputs are physical pixels. Controls retain 48dp hit areas on normal displays. */
    @JvmStatic fun geometry(width: Int, height: Int, density: Float, fontScale: Float, clean: Boolean): DockGeometry {
        val d = if (density.isFinite() && density > 0f) density else 1f
        fun px(v: Int) = (v*d).roundToInt()
        val margin = px(12)
        val tool = px(54)
        val stacked = width < px(320)
        val barHeight = (px(if (fontScale > 1.3f) 72 else 60)).coerceAtMost(height.coerceAtLeast(1))
        val available = (width - margin * 2 - (if (!clean && !stacked) tool + px(8) else 0)).coerceAtLeast(1)
        val barWidth = minOf(available, px(if (clean) 300 else 450))
        val toolHeight = minOf(px(108), (height - 2*margin - (if(stacked) barHeight+px(8) else 0)).coerceAtLeast(1))
        return DockGeometry(barWidth, barHeight, toolHeight, margin, stacked)
    }
}
