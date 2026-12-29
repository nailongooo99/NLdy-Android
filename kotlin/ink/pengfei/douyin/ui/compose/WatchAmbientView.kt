package ink.pengfei.douyin.ui.compose

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.DecelerateInterpolator
import ink.pengfei.douyin.ui.GlassPolicy

/** Low-cost colour wash behind letterboxed media. No extra frame captures. */
class WatchAmbientView(context: Context):View(context) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var first=Color.BLACK
    private var second=Color.BLACK
    private var animator:ValueAnimator?=null
    fun reset() { animator?.cancel();first=Color.BLACK;second=Color.BLACK;shader();invalidate() }
    fun update(a:Int,b:Int) {
        val targetA=darken(a,.48f);val targetB=darken(b,.45f)
        val fromA=first;val fromB=second
        animator?.cancel()
        if(fromA==targetA && fromB==targetB) return
        animator=ValueAnimator.ofFloat(0f,1f).apply {
            duration=300L;interpolator=DecelerateInterpolator()
            addUpdateListener {
                val f=it.animatedValue as Float
                first=blend(fromA,targetA,f);second=blend(fromB,targetB,f);shader();invalidate()
            }
            start()
        }
    }
    private fun darken(c:Int,f:Float)=Color.rgb((Color.red(c)*f).toInt(),(Color.green(c)*f).toInt(),(Color.blue(c)*f).toInt())
    private fun blend(a:Int,b:Int,t:Float)=Color.rgb(GlassPolicy.blendChannel(Color.red(a),Color.red(b),t),
        GlassPolicy.blendChannel(Color.green(a),Color.green(b),t),GlassPolicy.blendChannel(Color.blue(a),Color.blue(b),t))
    private fun shader() {
        paint.shader=if(width>0 && height>0) LinearGradient(0f,0f,width.toFloat(),height.toFloat(),
            intArrayOf(first,second,Color.BLACK),floatArrayOf(0f,.58f,1f),Shader.TileMode.CLAMP) else null
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) { super.onSizeChanged(w,h,oldw,oldh);shader() }
    override fun onDraw(canvas:Canvas) { if(paint.shader!=null) canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint) }
    override fun onDetachedFromWindow() { animator?.cancel();super.onDetachedFromWindow() }
}
