package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Material 3 Expressive alert dialog metrics: `28.dp` container, `CircleShape` spring-morph buttons. */
object NuphosDialogDefaults {
    val MaxWidth: Dp = 332.dp
    /** The least space between the alert and the screen's edge. */
    val ScreenMargin: Dp = 32.dp
    val CornerRadius: Dp = 28.dp
    val Padding: Dp = 24.dp
    /** The gap between the title and the message. */
    val TitleSpacing: Dp = 10.dp
    /** The gap between the message and the buttons. */
    val ButtonsSpacing: Dp = 22.dp
    val ButtonSpacing: Dp = 10.dp
    val ButtonHeight: Dp = 48.dp
    const val PressedScale = 0.97f
    const val DisabledAlpha = 0.4f
}

/**
 * Pure Material 3 Expressive alert dialog: `28.dp` rounded `surfaceContainerHigh` card with
 * full-pill [NuphosDialogButton] actions side by side at the bottom.
 */
@Composable
fun NuphosAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(NuphosDialogDefaults.CornerRadius)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier
                .padding(horizontal = NuphosDialogDefaults.ScreenMargin)
                .widthIn(max = NuphosDialogDefaults.MaxWidth)
                .fillMaxWidth()
                .clip(shape)
                .background(scheme.surfaceContainerHigh, shape)
                .padding(NuphosDialogDefaults.Padding),
        ) {
            if (icon != null) {
                Box(Modifier.fillMaxWidth().padding(bottom = NuphosDialogDefaults.TitleSpacing), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { icon() }
                }
            }
            if (title != null) {
                CompositionLocalProvider(LocalContentColor provides scheme.onSurface, LocalTextStyle provides IosText.headline) { title() }
            }
            if (text != null) {
                if (title != null) Spacer(Modifier.height(NuphosDialogDefaults.TitleSpacing))
                CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant, LocalTextStyle provides IosText.subheadline) { text() }
            }
            Spacer(Modifier.height(NuphosDialogDefaults.ButtonsSpacing))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NuphosDialogDefaults.ButtonSpacing)) {
                if (dismissButton != null) Box(Modifier.weight(1f)) { dismissButton() }
                Box(Modifier.weight(1f)) { confirmButton() }
            }
        }
    }
}

/**
 * Pure Material 3 Expressive full-pill dialog button (`CircleShape` + [ButtonDefaults.shapes]
 * spring press morph).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosDialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    tone: ActionTone = ActionTone.Secondary,
    content: @Composable RowScope.() -> Unit,
) {
    NuphosActionButton(
        onClick = onClick,
        enabled = enabled,
        tone = if (destructive) ActionTone.Destructive else tone,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = NuphosDialogDefaults.ButtonHeight),
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides IosText.callout.copy(fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
        ) {
            content()
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2)
@Composable
private fun NuphosAlertDialogPreview() {
    NuphosTheme(darkTheme = false) {
        NuphosAlertDialog(
            onDismissRequest = {},
            title = { Text("Archive this Bot?") },
            text = { Text("Its chats stay, and you can restore it later.") },
            dismissButton = { NuphosDialogButton(onClick = {}) { Text("Cancel") } },
            confirmButton = { NuphosDialogButton(onClick = {}, destructive = true) { Text("Archive") } },
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312)
@Composable
private fun NuphosAlertDialogDarkPreview() {
    NuphosTheme(darkTheme = true) {
        NuphosAlertDialog(
            onDismissRequest = {},
            title = { Text("Couldn't send") },
            text = { Text("Check your connection and try again.") },
            confirmButton = { NuphosDialogButton(onClick = {}) { Text("OK") } },
        )
    }
}
