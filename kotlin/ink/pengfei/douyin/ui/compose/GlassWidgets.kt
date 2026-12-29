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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ink.pengfei.douyin.ui.IconView
import ink.pengfei.douyin.ui.Ui
import ink.pengfei.douyin.util.Images

// Compose foundations only: no Material/stock theme. Reuse NLdy original icon artwork.
@Composable internal fun GlassText(text: String, size: Int, color: Color = Color.White,
                                  bold: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = size.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        lineHeight = (size + 4).sp), maxLines = lines, overflow = TextOverflow.Ellipsis)
}

@Composable internal fun GlassIcon(type: Int, color: Int, modifier: Modifier = Modifier, filled: Boolean = false) {
    AndroidView(factory = { c -> IconView(c, type, 22).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    } }, modifier = modifier.size(22.dp), update = {
        it.setType(type); it.setColor(color); it.setFilled(filled)
    })
}

@Composable internal fun ActionKey(type: Int, label: String, color: Int = 0xFFFFFFFF.toInt(),
                                   filled: Boolean = false, modifier: Modifier = Modifier,
                                   onClick: () -> Unit) {
    Box(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        GlassIcon(type, color, filled = filled)
    }
}

@Composable internal fun Avatar(url: String, name: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = "打开${name}的主页" }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF3A3A3C)),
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
