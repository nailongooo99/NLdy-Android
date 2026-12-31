package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ink.pengfei.douyin.model.Aweme
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.ui.CouiTokens

/** Metadata + real interaction callbacks; native comment list remains paginated. */
class WatchDetailHeader(context: Context, private val action: Action) : FrameLayout(context) {
    fun interface Action { fun run(index: Int) }
    private data class State(val name:String="",val avatar:String="",val metadata:String="",val desc:String="",
        val liked:Boolean=false,val likes:Long=0,val collected:Boolean=false,val collections:Long=0,
        val followed:Boolean=false,val shares:Long=0)
    private var state by mutableStateOf(State())
    init {
        val content=ComposeView(context).apply {
            id=View.generateViewId()
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { CouiVideoTheme { DetailContent() } }
        }
        addView(content,LayoutParams(-1,-2))
    }
    fun bind(item: Aweme?) {
        if(item==null) { state=State(); return }
        val info=listOfNotNull(Aweme.formatPublishDate(item.createTime).takeIf{it.isNotBlank()},
            item.ipAttribution.orEmpty().takeIf{it.isNotBlank()}?.let{"IP属地 $it"},
            item.resolutionBadge().takeIf { it.isNotBlank() }).joinToString(" · ")
        state=State(item.authorName.orEmpty(),item.authorAvatar.orEmpty(),info,item.desc.orEmpty(),
            item.userDigged==1,item.diggCount,item.userCollected==1,item.collectCount,
            item.authorFollowStatus==1 || item.authorFollowStatus==2,item.shareCount)
    }
    @Composable private fun DetailContent() {
        Column(Modifier.fillMaxWidth().padding(bottom=12.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Avatar(state.avatar,state.name,onClick={action.run(0)})
                Column(Modifier.weight(1f).padding(start=4.dp,end=4.dp)) {
                    GlassText(state.name.ifBlank { "作品作者" },17,bold=true)
                    if(state.metadata.isNotBlank()) GlassText(state.metadata,12,Color(Ui.VIDEO_MUTED),lines=2)
                }
                io.github.suqi8.coui.kmp.basic.TextButton(
                    text=if(state.followed) "已关注" else "关注",
                    onClick={action.run(1)},
                    minWidth=52.dp,minHeight=44.dp,
                    colors=if(state.followed) io.github.suqi8.coui.kmp.basic.ButtonDefaults.textButtonColors()
                        else io.github.suqi8.coui.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                    textStyle=io.github.suqi8.coui.kmp.theme.COUITheme.textStyles.buttonM
                )
            }
            if(state.desc.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GlassText(state.desc,15,lines=12,modifier=Modifier.fillMaxWidth().padding(horizontal=4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(GlassShape(CouiTokens.REGULAR_RADIUS.dp)).background(Color(Ui.VIDEO_FILL)).padding(4.dp),
                verticalAlignment=Alignment.CenterVertically) {
                DetailAction(Modifier.weight(1f),IconView.HEART,Ui.count(state.likes),state.liked,2)
                DetailAction(Modifier.weight(1f),IconView.STAR,Ui.count(state.collections),state.collected,3)
                DetailAction(Modifier.weight(1f),IconView.SHARE,"分享",false,4)
                DetailAction(Modifier.weight(1f),IconView.SLIDERS,"设置",false,5)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(Ui.VIDEO_SEPARATOR)))
            Spacer(Modifier.height(8.dp))
            GlassText("评论",16,bold=true)
        }
    }
    @Composable private fun DetailAction(modifier: Modifier,type:Int,label:String,active:Boolean,index:Int) {
        Column(modifier.heightIn(min=58.dp).clip(GlassShape(CouiTokens.COMPACT_RADIUS.dp))
            .clickable(role=Role.Button,onClick={action.run(index)}),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            GlassIcon(type,if(active) Ui.VIDEO_ACCENT else 0xFFFFFFFF.toInt(),filled=active)
            Spacer(Modifier.height(4.dp))
            GlassText(label,12)
        }
    }
}
