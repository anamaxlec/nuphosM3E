package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Places a popup below its anchor, or above it when there is no room below, aligned to the anchor's
 * leading edge and kept [inset] from the window's edges. [gap] is the room left between the two.
 * [shadowInset] accounts for transparent shadow breathing padding on all four sides of the popup.
 */
@Composable
fun rememberAnchoredPopupPosition(
    inset: Dp = NuphosMenuDefaults.ScreenMargin,
    gap: Dp = 0.dp,
    shadowInset: Dp = 0.dp,
): PopupPositionProvider {
    val density = LocalDensity.current
    val insetPx = with(density) { inset.roundToPx() }
    val gapPx = with(density) { gap.roundToPx() }
    val shadowPx = with(density) { shadowInset.roundToPx() }
    return remember(insetPx, gapPx, shadowPx) { object : PopupPositionProvider {
        override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
            layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
            val contentW = (popupContentSize.width - 2 * shadowPx).coerceAtLeast(1)
            val contentH = (popupContentSize.height - 2 * shadowPx).coerceAtLeast(1)
            val x = (if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left else anchorBounds.right - contentW)
                .coerceIn(insetPx, (windowSize.width - contentW - insetPx).coerceAtLeast(insetPx))
            val below = anchorBounds.bottom + gapPx
            val y = (if (below + contentH <= windowSize.height - insetPx) below
                else anchorBounds.top - gapPx - contentH)
                .coerceIn(insetPx, (windowSize.height - contentH - insetPx).coerceAtLeast(insetPx))
            return IntOffset(x - shadowPx, y - shadowPx)
        }
    } }
}

/** [max], narrowed to fit the window with [NuphosMenuDefaults.ScreenMargin] on each side. */
@Composable
fun anchoredPopupWidth(max: Dp): Dp {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return minOf(max, (width - NuphosMenuDefaults.ScreenMargin * 2).coerceAtLeast(1.dp))
}

/** Share the menu's anchored springs, scrolling, shadow and selected states with the attachment menu. */
@Composable
fun NuphosPopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    /** As [NuphosMenu]'s: `false` keeps the keyboard of the text field the popover belongs to. */
    focusable: Boolean? = null,
    /** Immediately clears the popup when a row hands off to a child floating sheet. */
    instantExit: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val width = anchoredPopupWidth(332.dp)
    NuphosMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        focusable = focusable,
        instantExit = instantExit,
        config = NuphosMenuConfig(minWidth = width, maxWidth = width),
        content = content,
    )
}

@Composable
fun NuphosPopoverRow(
    title: String,
    icon: Int,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    detail: String? = null,
    detailColor: Color = Color.Unspecified,
    picker: Boolean = false,
) {
    val described = if (contentDescription == null) modifier else modifier.semantics { this.contentDescription = contentDescription }
    NuphosMenuItem(
        text = title,
        supportingText = value,
        modifier = described,
        enabled = enabled,
        onClick = onClick,
        leadingIcon = {
            Icon(painterResource(icon), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        },
        trailingIcon = {
            Icon(
                painterResource(if (picker) R.drawable.share_lucide_chevrons_up_down else R.drawable.chat_lucide_chevron_right),
                null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        detail = detail?.let { notice ->
            { Text(notice, style = MaterialTheme.typography.bodySmall, color = detailColor.takeOrElse { MaterialTheme.colorScheme.primary }) }
        },
    )
}

@Composable
fun NuphosPopoverPickerRow(
    title: String,
    icon: Int,
    choices: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** As [NuphosMenu]'s: `false` keeps the keyboard while the choices are open (the composer's settings). */
    focusable: Boolean? = null,
) {
    var open by remember { mutableStateOf(false) }
    var dismissedAt by remember { mutableLongStateOf(0L) }
    val canPick = enabled && choices.isNotEmpty()
    Box {
        NuphosPopoverRow(
            title = title,
            icon = icon,
            value = choices.firstOrNull { it.first == selected }?.second ?: selected.orEmpty(),
            onClick = {
                if (open) open = false
                else if (android.os.SystemClock.uptimeMillis() - dismissedAt > 200L) open = true
            },
            modifier = modifier,
            enabled = canPick,
            picker = true,
        )
        NuphosMenu(
            expanded = open && canPick,
            onDismissRequest = {
                if (open) {
                    open = false
                    dismissedAt = android.os.SystemClock.uptimeMillis()
                }
            },
            focusable = focusable,
        ) {
            choices.forEach { (value, name) ->
                NuphosMenuItem(
                    text = name,
                    selected = value == selected,
                    enabled = canPick,
                    modifier = Modifier.testTag("popover-choice-$value"),
                    onClick = { open = false; if (value != selected) onSelect(value) },
                )
            }
        }
    }
}
