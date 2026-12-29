package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import ink.pengfei.douyin.ui.GlasmioTokens
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        val palette=Ui.palette()
        BoxWithConstraints(Modifier.fillMaxSize().padding(GlasmioTokens.NAV_LENS_INSET.dp)) {
            val slot=maxWidth/labels.size
            val lensOffset by animateDpAsState(slot*selectedTab,
                spring(dampingRatio=.8f, stiffness=Spring.StiffnessLow),label="Glasmio tab lens")
            // Glasmio's non-refraction tab indicator is a 10% semantic capsule.
            Box(Modifier.offset(x=lensOffset).width(slot).fillMaxHeight()
                .clip(CircleShape).background(Color(palette.restingLens)))
            Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
                labels.forEachIndexed { i,label ->
                    val active=selectedTab==i
                    Column(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .clickable(role=Role.Tab,onClick={
                            if(i!=selectedTab) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            onTab.select(i)
                        }).semantics { selected=active },
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                        Box(Modifier.size(GlasmioTokens.NAV_ICON_SLOT.dp),contentAlignment=Alignment.Center) {
                            GlassIcon(icons[i],if(active) palette.accent else palette.content,
                                size=GlasmioTokens.NAV_ICON_INK)
                        }
                        Spacer(Modifier.height(1.dp))
                        BasicText(label,style=TextStyle(color=Color(palette.content),
                            fontSize=GlasmioTokens.NAV_LABEL_SIZE.sp,lineHeight=13.sp,
                            fontWeight=if(active) FontWeight(590) else FontWeight.Medium),
                            maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
