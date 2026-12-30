package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.ui.CouiTokens

/** Real callbacks into the existing FeedView, not simulated tool entries. */
class WatchToolPanel(context: Context, private val labels:Array<String>, private val icons:IntArray,
                     private val picker: Picker, private val close: Runnable): FrameLayout(context) {
    fun interface Picker { fun pick(index:Int) }
    init {
        background=Ui.sheet(context,true)
        val host=ComposeView(context).apply {
            id=View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { CouiVideoTheme { Panel() } }
        }
        addView(host,LayoutParams(-1,-1))
        isClickable=true
    }
    @Composable private fun Panel() {
        Column(Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                GlassText("工具",22,bold=true,modifier=Modifier.weight(1f))
                ActionKey(IconView.CLOSE,"收起工具",onClick={close.run()})
            }
            Spacer(Modifier.height(8.dp))
            labels.indices.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    row.forEach { i ->
                        Row(Modifier.weight(1f).heightIn(min=54.dp).clip(GlassShape(CouiTokens.REGULAR_RADIUS.dp))
                            .background(Color(Ui.VIDEO_FILL)).clickable(role=Role.Button,onClick={picker.pick(i)})
                            .padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
                            GlassIcon(icons.getOrElse(i){IconView.MORE},0xFFFFFFFF.toInt())
                            Spacer(Modifier.width(8.dp))
                            GlassText(labels[i],13,lines=2,modifier=Modifier.weight(1f))
                        }
                    }
                    if(row.size==1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
