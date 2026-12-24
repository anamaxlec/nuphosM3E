package ai.nuphos.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Shared corner radii aligned with iOS `Theme.Radius` (`10pt` buttons, `14pt` cards).
 *
 * Prefer [NuphosTheme.shapes] in Compose components; use [NuphosRadius] when a caller needs the
 * raw `Dp` value (such as segmented list-row corners).
 */
object NuphosRadius {
    val button = RoundedCornerShape(10.dp)
    /** `Theme.Radius.card`, for cards and grouped rows drawn a row at a time. */
    val cardCorner = 14.dp
    val card = RoundedCornerShape(cardCorner)
}

/**
 * Material 3 Expressive corner ladder: 8 / 10 / 14 / 20 / 32. The top of the scale is deliberately
 * rounder, as M3E's large radii are its visible signature: `extraLarge` (32dp) is the composer
 * capsule and modal surfaces. Pill-shaped badges and search fields use CircleShape explicitly.
 */
val NuphosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = NuphosRadius.button,
    medium = NuphosRadius.card,
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
