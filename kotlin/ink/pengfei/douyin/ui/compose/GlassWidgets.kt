package ink.pengfei.douyin.ui.compose

import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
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
import ink.pengfei.douyin.ui.GlasmioTokens
import ink.pengfei.douyin.ui.glasmioContour
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.util.Images

/** Shares the same portable continuous-curve contour with native backgrounds. */
internal class GlassShape(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p=android.graphics.Path()
        val corner=with(density) { radius.toPx() }
        glasmioContour(p,android.graphics.RectF(0f,0f,size.width,size.height),corner)
        return Outline.Generic(p.asComposePath())
    }
}

// Compose foundations only: Glasmio semantic roles and NLdy original icon artwork.
@Composable internal fun GlassText(text: String, size: Int, color: Color = Color.White,
                                  bold: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier) {
    val preset=GlasmioTokens.text(size.toFloat(),bold)
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = preset.size.sp,
        fontWeight = FontWeight(preset.weight), fontStyle = if(preset.italic) FontStyle.Italic else FontStyle.Normal, letterSpacing = preset.tracking.sp,
        lineHeight = preset.lineHeight.sp), maxLines = lines, overflow = TextOverflow.Ellipsis)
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
    Box(modifier.sizeIn(minWidth = GlasmioTokens.CONTROL_HEIGHT.dp, minHeight = GlasmioTokens.CONTROL_HEIGHT.dp)
        .clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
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
