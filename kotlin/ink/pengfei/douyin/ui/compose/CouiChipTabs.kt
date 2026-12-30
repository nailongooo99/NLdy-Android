package ink.pengfei.douyin.ui.compose

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.ChipTabRow
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import ink.pengfei.douyin.ui.Ui

/** Upstream chip row, with the existing Java page remaining the selection owner. */
class CouiChipTabs(context: Context, labels: Array<String>, private val offset: Int,
                   private val listener: OnTab) : FrameLayout(context) {
    fun interface OnTab { fun select(index: Int) }
    private val names = labels.toList()
    private var selected by mutableIntStateOf(0)
    private val host = ComposeView(context).apply {
        id = View.generateViewId()
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
            val dark = Ui.dark()
            val colors = remember(dark) { if (dark) darkColorScheme() else lightColorScheme() }
            COUITheme(colors = colors) {
                CompositionLocalProvider(LocalCOUIMaterialEffectEnabled provides true) {
                    ChipTabRow(tabs = names, selectedTabIndex = selected,
                        onTabSelected = { listener.select(it + offset) },
                        modifier = Modifier.fillMaxWidth(), materialEffect = true,
                        horizontalPadding = 0.dp)
                }
            }
        }
    }
    init { addView(host, LayoutParams(-1,-2)) }
    fun setSelection(index: Int) { selected = (index-offset).coerceIn(names.indices) }
}
