package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Retained constants and helpers for switch defaults tests. */
object NuphosSwitchDefaults {
    val TrackWidth: Dp = 64.dp
    val TrackHeight: Dp = 28.dp
    val ThumbWidth: Dp = 38.dp
    val ThumbHeight: Dp = 24.dp
    val ThumbInset: Dp = 2.dp
    const val DisabledAlpha = 0.5f

    fun offTrackColor(dark: Boolean): Color = Color(0xFF787880).copy(alpha = if (dark) 0.32f else 0.16f)

    fun thumbOffset(checked: Boolean): Dp = if (checked) TrackWidth - ThumbWidth - ThumbInset else ThumbInset
}

/**
 * Native Material 3 Expressive toggle [Switch] with checked checkmark icon inside the expressive
 * expanding thumb and warm neutral tonal track styling.
 */
@Composable
fun NuphosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2)
@Composable
private fun NuphosSwitchPreview() {
    NuphosTheme(darkTheme = false) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosSwitch(checked = true, onCheckedChange = {})
            NuphosSwitch(checked = false, onCheckedChange = {})
            NuphosSwitch(checked = true, onCheckedChange = {}, enabled = false)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312)
@Composable
private fun NuphosSwitchDarkPreview() {
    NuphosTheme(darkTheme = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosSwitch(checked = true, onCheckedChange = {})
            NuphosSwitch(checked = false, onCheckedChange = {})
        }
    }
}
