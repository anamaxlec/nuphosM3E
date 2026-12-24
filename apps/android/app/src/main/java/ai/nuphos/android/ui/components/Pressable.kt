package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.LocalIndicationActive
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.launch

/** A tap target that darkens a little while pressed, focused or hovered, in place of Material's ripple. */
@Composable
internal fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val active = LocalIndicationActive.current
    var pressed by remember(source) { mutableStateOf(false) }
    var focused by remember(source) { mutableStateOf(false) }
    var hovered by remember(source) { mutableStateOf(false) }
    LaunchedEffect(source, active) {
        val presses = mutableListOf<PressInteraction.Press>()
        val focuses = mutableListOf<FocusInteraction.Focus>()
        val hovers = mutableListOf<HoverInteraction.Enter>()
        launch {
            snapshotFlow { active.value }.collect { visible ->
                if (!visible) {
                    presses.clear()
                    focuses.clear()
                    hovers.clear()
                    pressed = false
                    focused = false
                    hovered = false
                }
            }
        }
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> if (active.value) presses.add(interaction)
                is PressInteraction.Release -> presses.remove(interaction.press)
                is PressInteraction.Cancel -> presses.remove(interaction.press)
                is FocusInteraction.Focus -> if (active.value) focuses.add(interaction)
                is FocusInteraction.Unfocus -> focuses.remove(interaction.focus)
                is HoverInteraction.Enter -> if (active.value) hovers.add(interaction)
                is HoverInteraction.Exit -> hovers.remove(interaction.enter)
            }
            pressed = presses.isNotEmpty()
            focused = focuses.isNotEmpty()
            hovered = hovers.isNotEmpty()
        }
    }
    val veil = NuphosTheme.colors.textPrimary.copy(alpha = if (pressed) 0.1f else 0.05f)
    return drawWithContent {
        drawContent()
        if (active.value && (pressed || focused || hovered)) drawRect(veil)
    }.combinedClickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = role,
        onLongClickLabel = onLongClickLabel,
        onLongClick = onLongClick,
        onClick = onClick,
    )
}
