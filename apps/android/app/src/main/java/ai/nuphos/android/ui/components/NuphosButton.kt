package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import ai.nuphos.android.ui.theme.LocalDarkTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material 3 Expressive button metrics: full-pill `CircleShape`, `52.dp` height, spring press morph. */
object NuphosButtonDefaults {
    /** Expressive pill height (`52.dp`). */
    val MinHeight: Dp = 52.dp
    val CompactPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    val ContentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    /** The space between an icon and the label. */
    val IconSpacing: Dp = 10.dp
    /** Retained scale helper for defaults tests. */
    const val PressedScale = 0.97f

    /** The label style: callout, medium weight. */
    val TextStyle: TextStyle = IosText.callout.copy(fontWeight = FontWeight.Medium)

    /** A distinct step above both the page and its grouped rows, even in dark mode. */
    @Composable
    fun tonalContainer(): Color = with(MaterialTheme.colorScheme) {
        onSurface.copy(alpha = if (LocalDarkTheme.current) 0.19f else 0.15f).compositeOver(surfaceContainer)
    }

    @Composable
    fun colors(tone: ActionTone) = with(MaterialTheme.colorScheme) {
        ButtonDefaults.buttonColors(
            containerColor = when (tone) {
                ActionTone.Primary -> primary
                ActionTone.Secondary -> tonalContainer()
                ActionTone.Chrome -> NuphosChromeDefaults.containerColor(this)
                ActionTone.Destructive -> error.copy(alpha = 0.16f).compositeOver(errorContainer)
            },
            contentColor = when (tone) {
                ActionTone.Primary -> onPrimary
                ActionTone.Secondary, ActionTone.Chrome -> onSurface
                ActionTone.Destructive -> onErrorContainer
            },
            disabledContainerColor = onSurface.copy(alpha = 0.08f),
            disabledContentColor = onSurface.copy(alpha = 0.42f),
        )
    }

    /** Primary fill color. */
    @Composable
    fun containerColor(enabled: Boolean): Color = colors(ActionTone.Primary).let { if (enabled) it.containerColor else it.disabledContainerColor }

    /** Primary label color. */
    @Composable
    fun contentColor(enabled: Boolean): Color = colors(ActionTone.Primary).let { if (enabled) it.contentColor else it.disabledContentColor }

    /** Retained scale helper for defaults tests. */
    fun scaleFor(pressed: Boolean, enabled: Boolean): Float = if (pressed && enabled) PressedScale else 1f
}

/** [Chrome] is the borderless top-bar fill ([NuphosChromeDefaults]) for header text pills such as `Cancel`. */
enum class ActionTone { Primary, Secondary, Destructive, Chrome }

/** Compact actions in cards, forms, sheets and toolbars share the same press morph and ink. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: ActionTone = ActionTone.Secondary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shapes = ButtonDefaults.shapes(shape = CircleShape),
        colors = NuphosButtonDefaults.colors(tone),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * Primary Material 3 Expressive pill button (`CircleShape` + [ButtonDefaults.shapes] spring press
 * morph, `52.dp` comfortable height).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = NuphosButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.(contentColor: Color) -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val contentColor = NuphosButtonDefaults.contentColor(enabled)
    NuphosActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = NuphosButtonDefaults.MinHeight),
        enabled = enabled,
        tone = ActionTone.Primary,
        contentPadding = contentPadding,
        interactionSource = source,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NuphosButtonDefaults.IconSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(contentColor)
        }
    }
}

/** A [NuphosButton] with a text label, and [icon] before it when given. */
@Composable
fun NuphosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    icon: (@Composable (tint: Color) -> Unit)? = null,
) {
    NuphosButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
    ) { contentColor ->
        icon?.invoke(contentColor)
        Text(
            text = text,
            style = NuphosButtonDefaults.TextStyle.copy(color = contentColor, textAlign = TextAlign.Center),
        )
    }
}

/**
 * Secondary Material 3 Expressive filled tonal pill button (`CircleShape` + [ButtonDefaults.shapes]
 * spring press morph, shared tonal fill, `52.dp` height).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    NuphosActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = NuphosButtonDefaults.MinHeight),
        enabled = enabled,
        contentPadding = NuphosButtonDefaults.ContentPadding,
    ) {
        Text(
            text = text,
            style = NuphosButtonDefaults.TextStyle.copy(textAlign = TextAlign.Center),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2)
@Composable
private fun NuphosButtonPreview() {
    NuphosTheme(darkTheme = false) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosButton(text = "Continue", onClick = {}, modifier = Modifier.defaultMinSize(minWidth = 280.dp))
            NuphosButton(text = "Continue", onClick = {}, enabled = false, modifier = Modifier.defaultMinSize(minWidth = 280.dp))
            NuphosSecondaryButton(text = "Sign In Again", onClick = {}, modifier = Modifier.defaultMinSize(minWidth = 280.dp))
            NuphosButton(
                text = "Continue with Google",
                onClick = {},
                modifier = Modifier.defaultMinSize(minWidth = 280.dp),
                icon = { tint -> PreviewIcon(tint) },
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312)
@Composable
private fun NuphosButtonDarkPreview() {
    NuphosTheme(darkTheme = true) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NuphosButton(text = "Continue", onClick = {}, modifier = Modifier.defaultMinSize(minWidth = 280.dp))
            NuphosButton(text = "Continue", onClick = {}, enabled = false, modifier = Modifier.defaultMinSize(minWidth = 280.dp))
        }
    }
}

@Composable
private fun PreviewIcon(tint: Color) {
    Image(painterResource(R.drawable.login_apple), contentDescription = null, modifier = Modifier.size(20.dp), colorFilter = ColorFilter.tint(tint))
}
