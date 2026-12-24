package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The one chrome fill shared by every top-bar control (Home's account circle and [+ | computer] capsule,
 * back/more buttons, title pills, sheet and floating-dialog header buttons), Home's navigation bar and the
 * chat composer, so the top and bottom chrome read as the same grey in Light and Dark.
 */
object NuphosChromeDefaults {
    /** The chrome fill for [scheme]: `surfaceContainerHigh` (Light `#EEECE8`, Dark `#272624`). */
    fun containerColor(scheme: ColorScheme): Color = scheme.surfaceContainerHigh

    /** The chrome fill of the current theme. */
    @Composable
    fun containerColor(): Color = containerColor(MaterialTheme.colorScheme)
}

/** Shared M3E tonal icon button geometry for top bars and modal headers. */
object NuphosIconButtonDefaults {
    /** Visual tonal circle diameter (matches Home's 44dp top bar controls). */
    val Size: Dp = 44.dp
    /** Minimum 48dp accessible touch target. */
    val TouchTarget: Dp = 48.dp
    /** Inner glyph size centered in the tonal circle. */
    val IconSize: Dp = 16.dp
    /** Borderless M3E tonal button: 0dp stroke. */
    val BorderWidth: Dp = 0.dp
    /** Legacy pressed alpha helper retained for defaults tests. */
    const val PressedAlpha = 0.5f
    /** Disabled icon alpha. */
    const val DisabledIconAlpha = 0.4f

    /** The chrome fill shared by every top bar, Home's navigation bar and the chat composer (borderless). */
    @Composable
    fun containerColor(): Color = NuphosChromeDefaults.containerColor()

    /** Borderless M3E tonal surface. */
    @Composable
    fun borderColor(): Color = Color.Transparent

    /** Icon foreground tint, dimmed when disabled. */
    @Composable
    fun contentColor(enabled: Boolean): Color =
        MaterialTheme.colorScheme.onSurface.let { if (enabled) it else it.copy(alpha = DisabledIconAlpha) }

    /** Retained opacity helper for unit tests. */
    fun alphaFor(pressed: Boolean, enabled: Boolean): Float = if (pressed && enabled) PressedAlpha else 1f
}

/**
 * Pure Material 3 Expressive filled tonal icon button (borderless,
 * shape-morph press via [IconButtonDefaults.shapes]) unified across all top bars and sheet headers.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable (tint: Color) -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val fg = NuphosIconButtonDefaults.contentColor(enabled)
    val faceScale = NuphosIconButtonDefaults.Size / NuphosIconButtonDefaults.TouchTarget
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        interactionSource = source,
        // Expose the whole target to accessibility, keeping the tonal face inset.
        modifier = modifier
            .size(NuphosIconButtonDefaults.TouchTarget)
            .semantics { this.contentDescription = contentDescription }
            .drawWithContent { scale(faceScale) { this@drawWithContent.drawContent() } },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = NuphosIconButtonDefaults.containerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = NuphosIconButtonDefaults.containerColor().copy(alpha = 0.6f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = NuphosIconButtonDefaults.DisabledIconAlpha),
        ),
    ) {
        Box(Modifier.size(NuphosIconButtonDefaults.IconSize / faceScale), contentAlignment = Alignment.Center) {
            content(fg)
        }
    }
}

/** A transparent action inside an existing surface, with the same press morph as header buttons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosPlainIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        shapes = IconButtonDefaults.shapes(),
        content = content,
    )
}

@Composable
private fun PreviewIcon(tint: Color) {
    Image(painterResource(R.drawable.login_chevron_left), contentDescription = null, colorFilter = ColorFilter.tint(tint))
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2)
@Composable
private fun NuphosIconButtonPreview() {
    NuphosTheme(darkTheme = false) {
        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosIconButton(onClick = {}, contentDescription = "Back") { PreviewIcon(it) }
            NuphosIconButton(onClick = {}, contentDescription = "Back", enabled = false) { PreviewIcon(it) }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312)
@Composable
private fun NuphosIconButtonDarkPreview() {
    NuphosTheme(darkTheme = true) {
        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosIconButton(onClick = {}, contentDescription = "Back") { PreviewIcon(it) }
            NuphosIconButton(onClick = {}, contentDescription = "Back", enabled = false) { PreviewIcon(it) }
        }
    }
}
