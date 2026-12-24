package ai.nuphos.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared M3E segmented-card metrics (`24.dp` outer, `4.dp` inner, `2.dp` gap, borderless tonal fill). */
object M3eSegmentedDefaults {
    val OuterRadius: Dp = 24.dp
    val InnerRadius: Dp = 4.dp
    val Gap: Dp = 2.dp
}

/** Expressive segmented corner shape for an item at [index] inside a group of [count] items. */
fun m3eSegmentShape(
    index: Int,
    count: Int,
    outer: Dp = M3eSegmentedDefaults.OuterRadius,
    inner: Dp = M3eSegmentedDefaults.InnerRadius,
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outer)
    index == 0 -> RoundedCornerShape(
        topStart = outer,
        topEnd = outer,
        bottomStart = inner,
        bottomEnd = inner,
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = inner,
        topEnd = inner,
        bottomStart = outer,
        bottomEnd = outer,
    )
    else -> RoundedCornerShape(inner)
}

/** Section header placed outside above an M3E segmented card group. */
@Composable
fun M3eSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** A vertical stack of borderless M3E segmented items with `2.dp` gaps and `24.dp` outer / `4.dp` inner corners. */
@Composable
fun M3eSegmentedItems(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(M3eSegmentedDefaults.Gap),
    ) {
        items.forEachIndexed { index, item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = m3eSegmentShape(index, items.size),
                color = containerColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                item()
            }
        }
    }
}
