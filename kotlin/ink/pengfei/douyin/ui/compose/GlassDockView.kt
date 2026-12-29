package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui

/** Shared shell navigation. Only non-playing pages use this dock. */
class GlassDockView(context: Context, private val onTab: OnTab) : FrameLayout(context) {
    fun interface OnTab { fun select(index: Int) }
    private var selectedTab by mutableIntStateOf(2)
    private val labels = listOf("直播","关注","推荐","搜索","我的")
    private val icons = listOf(IconView.LIVE,IconView.FRIENDS,IconView.PLAY_CIRCLE,IconView.SEARCH,IconView.USER)
    init {
        background=Ui.glass(context,100f,false,false)
        val content=ComposeView(context).apply {
            id=View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { DockContent() }
        }
        addView(content,LayoutParams(-1,-1))
    }
    fun setSelection(value: Int) { selectedTab=value.coerceIn(labels.indices) }
    @Composable private fun DockContent() {
        val dark=Ui.dark()
        Row(Modifier.fillMaxSize().padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            labels.forEachIndexed { i,label ->
                val active=selectedTab==i
                val shape=RoundedCornerShape(28.dp)
                var panel=Modifier.weight(1f).fillMaxHeight().clip(shape)
                if(active) panel=panel.background(Brush.verticalGradient(
                    listOf(Color(if(dark) 0x45FFFFFF else 0xD0FFFFFF.toInt()),Color(if(dark) 0x1AFFFFFF else 0xFFE5E5EA.toInt()))))
                    .border(0.6.dp,Color(if(dark) 0x75FFFFFF else 0xC0FFFFFF.toInt()),shape)
                Column(panel.clickable(role=Role.Tab,onClick={
                    if(i!=selectedTab) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    onTab.select(i)
                }).semantics { selected=active },
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                    val fg=if(active) Ui.TEXT else Ui.TEXT_2
                    GlassIcon(icons[i],fg)
                    Spacer(Modifier.height(3.dp))
                    GlassText(label,11,Color(fg),active)
                }
            }
        }
    }
}
