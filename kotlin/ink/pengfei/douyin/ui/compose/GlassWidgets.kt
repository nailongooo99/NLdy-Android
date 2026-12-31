package ink.pengfei.douyin.ui.compose

import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.CouiTokens
import ink.pengfei.douyin.ui.couiContour
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.util.Images

/** The same upstream geometry in Compose and Android Canvas. */
internal fun GlassShape(radius: Dp): Shape = SquircleShape(radius)

/** Playback chrome is dark independently of the app's browsing theme. */
@Composable internal fun CouiVideoTheme(content: @Composable () -> Unit) {
    val colors = remember { darkColorScheme() }
    COUITheme(colors = colors) {
        CompositionLocalProvider(LocalCOUIMaterialEffectEnabled provides true, content = content)
    }
}

@Composable internal fun GlassText(text: String, size: Int, color: Color = Color.White,
                                  bold: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier) {
    val preset=CouiTokens.text(size.toFloat(),bold)
    val styles=COUITheme.textStyles
    val style=when(preset.size) {
        10 -> if(bold) styles.tag else styles.caption
        12 -> if(bold) styles.buttonS else styles.bodyXS
        13 -> styles.bodyS
        14 -> if(bold) styles.buttonM else styles.bodyM
        15 -> styles.bodyL
        16 -> if(bold) styles.headlineXS else styles.bodyXL
        18 -> styles.headlineS
        20 -> styles.headlineM
        24 -> styles.displayXS
        28 -> styles.headlineL
        32 -> styles.displayS
        36 -> styles.displayM
        48 -> styles.display
        else -> styles.displayL
    }
    Text(text, modifier, style = style.copy(color=color,fontWeight=FontWeight(preset.weight)),
        maxLines = lines, overflow = TextOverflow.Ellipsis)
}

@Composable internal fun GlassIcon(type: Int, color: Int, modifier: Modifier = Modifier, filled: Boolean = false, size: Int = 22) {
    AndroidView(factory = { c -> IconView(c, type, size).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    } }, modifier = modifier.size(size.dp), update = {
        it.setType(type); it.setColor(color); it.setFilled(filled)
    })
}

@Composable internal fun ActionKey(type: Int, label: String, color: Int = 0xFFFFFFFF.toInt(),
                                   filled: Boolean = false, modifier: Modifier = Modifier,
                                   onClick: () -> Unit) {
    IconButton(onClick = onClick,
        modifier = modifier.semantics { contentDescription = label },
        minHeight = CouiTokens.CONTROL_HEIGHT.dp, minWidth = CouiTokens.CONTROL_HEIGHT.dp,
        backgroundColor = Color.Transparent, material = true) {
        GlassIcon(type, color, filled = filled)
    }
}

@Composable internal fun Avatar(url: String, name: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = "打开${name}的主页" }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(Ui.VIDEO_AVATAR)),
            contentAlignment = Alignment.Center) {
            GlassText(name.take(1).ifBlank { "抖" }, 16, bold = true)
            if (url.isNotBlank()) AndroidView(factory = { c ->
                ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            }, modifier = Modifier.fillMaxSize(), update = { v ->
                val px = Ui.dp(v, 48f)
                val key = url + "#" + px + "#0"
                if (v.tag != key) Images.load(url, v, px, 0)
            })
        }
    }
}
