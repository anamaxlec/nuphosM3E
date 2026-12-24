package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.theme.NuphosRadius
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Measures of iOS's `.grouped` lists as the Boards tab sets them. */
internal object GroupedList {
    /** Between a card and the screen's edge. */
    val margin = 16.dp
    /** A row's content, and the line between rows, from its card's edge. */
    val inset = 14.dp
    /** The same for a row inside a folder. */
    val nestedInset = 36.dp
}

/** M3E segmented card row: `24.dp` outer / `4.dp` inner corners, `2.dp` gap, borderless `surfaceContainer` fill. */
@Composable
internal fun GroupedCard(first: Boolean, last: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val outer = M3eSegmentedDefaults.OuterRadius
    val inner = M3eSegmentedDefaults.InnerRadius
    val top = if (first) outer else inner
    val bottom = if (last) outer else inner
    Box(
        modifier
            .fillMaxWidth()
            .padding(
                start = GroupedList.margin,
                end = GroupedList.margin,
                bottom = if (last) 0.dp else M3eSegmentedDefaults.Gap,
            )
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer),
    ) { content() }
}

/** A row's content on its M3E segmented card. [modifier] carries what the row does. */
@Composable
internal fun GroupedRow(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    inset: Dp = GroupedList.inset,
    selected: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val bg = if (selected) {
        androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer
    } else {
        androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer
    }
    Row(
        Modifier.fillMaxWidth().background(bg)
            .then(modifier).heightIn(min = minHeight).padding(start = inset, end = GroupedList.inset),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The name over a card: 13 semibold, with an optional mark. */
@Composable
internal fun GroupedHeader(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = GroupedList.margin + 4.dp, end = GroupedList.margin, bottom = 6.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(13.dp), tint = NuphosTheme.colors.textTertiary)
        Text(text, style = IosText.footnote, fontWeight = FontWeight.SemiBold, color = NuphosTheme.colors.textSecondary)
    }
}
