package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.theme.NuphosTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive tonal text field metrics: `20.dp` rounded corners, borderless soft
 * `surfaceContainer` fill at rest, and a crisp `2.dp` focus/error ring.
 */
object NuphosTextFieldDefaults {
    /** Expressive field height (`54.dp`). */
    val MinHeight: Dp = 54.dp
    val HorizontalPadding: Dp = 18.dp
    /** The space between the label and the field, and between the field and its supporting text. */
    val LabelSpacing: Dp = 8.dp
    val IconSpacing: Dp = 12.dp
    /** High-radius M3E tonal field shape (`20.dp`). */
    val Shape = RoundedCornerShape(20.dp)
    /** Focus / error ring thickness; borderless at rest. */
    val BorderWidth: Dp = 2.dp

    /** The label above the field: subheadline, medium weight. */
    val LabelStyle: TextStyle = IosText.subheadline.copy(fontWeight = FontWeight.Medium)
    val TextStyle: TextStyle = IosText.body
    val SupportingTextStyle: TextStyle = IosText.footnote

    /** Soft M3E tonal container fill (`surfaceContainer`), slightly lifted on focus. */
    @Composable
    fun containerColor(enabled: Boolean, focused: Boolean = false): Color = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
        focused -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    /** The text's color. */
    @Composable
    fun textColor(enabled: Boolean): Color =
        if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    /** Focus / error ring color, or null (borderless) at rest. */
    @Composable
    fun borderColor(focused: Boolean, isError: Boolean): Color? = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primary
        else -> null
    }

    /** The supporting text's color. */
    @Composable
    fun supportingColor(isError: Boolean): Color =
        if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * Pure Material 3 Expressive tonal text field: `20.dp` rounded corners, borderless soft
 * `surfaceContainer` fill at rest, crisp `2.dp` `primary` focus ring (or `error` ring on error).
 */
@Composable
fun NuphosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    textStyle: TextStyle = NuphosTextFieldDefaults.TextStyle,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    trailingIcon: (@Composable (tint: Color) -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val invalidInput = stringResource(R.string.nuphos_field_invalid_input)
    val textColor = NuphosTextFieldDefaults.textColor(enabled)
    val borderColor = NuphosTextFieldDefaults.borderColor(focused, isError)
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { if (isError) error(supportingText ?: invalidInput) },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.copy(color = textColor),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        interactionSource = source,
        decorationBox = { innerTextField ->
            Column(verticalArrangement = Arrangement.spacedBy(NuphosTextFieldDefaults.LabelSpacing)) {
                if (label != null) {
                    BasicText(
                        text = label,
                        style = NuphosTextFieldDefaults.LabelStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NuphosTextFieldDefaults.Shape)
                        .background(NuphosTextFieldDefaults.containerColor(enabled, focused))
                        .then(
                            if (borderColor != null) {
                                Modifier.border(NuphosTextFieldDefaults.BorderWidth, borderColor, NuphosTextFieldDefaults.Shape)
                            } else {
                                Modifier
                            },
                        )
                        .defaultMinSize(minHeight = NuphosTextFieldDefaults.MinHeight)
                        .padding(
                            horizontal = NuphosTextFieldDefaults.HorizontalPadding,
                            vertical = if (singleLine) 0.dp else 14.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(NuphosTextFieldDefaults.IconSpacing),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    leadingIcon?.invoke(iconTint)
                    Box(Modifier.weight(1f), contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                        if (value.isEmpty() && placeholder != null) {
                            BasicText(
                                text = placeholder,
                                style = textStyle.copy(color = placeholderColor),
                            )
                        }
                        innerTextField()
                    }
                    trailingIcon?.invoke(iconTint)
                }
                if (supportingText != null) {
                    BasicText(
                        text = supportingText,
                        style = NuphosTextFieldDefaults.SupportingTextStyle.copy(color = NuphosTextFieldDefaults.supportingColor(isError)),
                    )
                }
            }
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2, widthDp = 360)
@Composable
private fun NuphosTextFieldPreview() {
    NuphosTheme(darkTheme = false) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            var email by remember { mutableStateOf("") }
            NuphosTextField(email, { email = it }, label = "Email address", placeholder = "you@example.com")
            NuphosTextField("name@example.com", {}, label = "Email address")
            NuphosTextField("name@example", {}, label = "Email address", isError = true, supportingText = "Enter a full email address")
            NuphosTextField("Locked", {}, label = "Workspace", enabled = false)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312, widthDp = 360)
@Composable
private fun NuphosTextFieldDarkPreview() {
    NuphosTheme(darkTheme = true) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            NuphosTextField("", {}, label = "Email address", placeholder = "you@example.com")
            NuphosTextField("name@example", {}, label = "Email address", isError = true, supportingText = "Enter a full email address")
        }
    }
}
