package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.ListPopupDefaults
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.ui.CouiTokens

/** Vertically unrolling tool strip: real callbacks, COUI popup material, safe solid fallback. */
class WatchToolPanel(context: Context, private val labels:Array<String>, private val icons:IntArray,
                     private val picker: Picker, private val close: Runnable): FrameLayout(context) {
    fun interface Picker { fun pick(index:Int) }
    private var frame by mutableStateOf<ImageBitmap?>(null)
    private val capture = if(COUI_BLUR_INCLUDED) DockGlassBackdrop(context) { frame=it } else null
    init {
        capture?.let { addView(it,LayoutParams(-1,-1)) }
        val host=ComposeView(context).apply {
            id=View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { CouiVideoTheme {
                val shape=GlassShape(CouiTokens.REGULAR_RADIUS.dp)
                Box(Modifier.fillMaxSize().clip(shape).background(ListPopupDefaults.backgroundColor())) {
                    ToolPopupMaterial(frame,shape) { Panel() }
                }
            } }
        }
        addView(host,LayoutParams(-1,-1))
        isClickable=true
    }
    fun setBackdropSource(page:View,live:GlassDockView.LiveTextureSource) {
        capture?.setSource(page,live)
        capture?.setActive(true)
    }
    @Composable private fun Panel() {
        Column(Modifier.fillMaxSize().padding(horizontal=10.dp,vertical=6.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                GlassText("工具",18,bold=true,modifier=Modifier.weight(1f).padding(start=10.dp))
                ActionKey(IconView.CLOSE,"收起工具",onClick={close.run()})
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(Ui.VIDEO_SEPARATOR)))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                labels.indices.forEach { i ->
                    Row(Modifier.fillMaxWidth().heightIn(min=48.dp)
                        .clip(GlassShape(CouiTokens.REGULAR_RADIUS.dp))
                        .clickable(role=Role.Button,onClick={picker.pick(i)})
                        .padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
                        GlassIcon(icons.getOrElse(i){IconView.MORE},0xFFFFFFFF.toInt())
                        Spacer(Modifier.width(12.dp))
                        GlassText(labels[i],14,lines=2,modifier=Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
