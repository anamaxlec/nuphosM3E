package ai.nuphos.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** The edge where the system bars and floating controls cover scrolling content. */
enum class NuphosFadeEdge { Top, Bottom }

object NuphosEdgeFadeDefaults {
    val TopFadeApron = 14.dp
    val ComposerFadeBand = 36.dp
}

/**
 * Keep text clear of the status icons and floating controls, then reveal the list
 * at the inner edge. Cache the gradient for this size without recording the list.
 */
fun Modifier.nuphosBackdropEdgeFade(tint: Color, edge: NuphosFadeEdge): Modifier = drawWithCache {
    val top = edge == NuphosFadeEdge.Top
    val height = size.height + if (top) NuphosEdgeFadeDefaults.TopFadeApron.toPx() else 0f
    val brush = if (top) {
        Brush.verticalGradient(
            0.00f to tint,
            0.42f to tint.copy(alpha = 0.98f),
            0.68f to tint.copy(alpha = 0.92f),
            0.78f to tint.copy(alpha = 0.76f),
            0.90f to tint.copy(alpha = 0.22f),
            1.00f to tint.copy(alpha = 0f),
            endY = height,
        )
    } else {
        Brush.verticalGradient(
            0.00f to tint.copy(alpha = 0f),
            0.25f to tint.copy(alpha = 0.12f),
            0.52f to tint.copy(alpha = 0.36f),
            0.78f to tint.copy(alpha = 0.68f),
            1.00f to tint.copy(alpha = 0.88f),
            endY = height,
        )
    }
    onDrawBehind {
        if (size.width > 0f && size.height > 0f) drawRect(brush, size = Size(size.width, height))
    }
}

/**
 * The band a floating composer keeps above its card ([NuphosEdgeFadeDefaults.ComposerFadeBand]): clear at its top,
 * [canvas] at the card, eased with smooth multi-stop falloff so neither edge reads as a seam.
 */
@Composable
fun NuphosComposerFadeBand(canvas: Color) {
    androidx.compose.foundation.layout.Spacer(
        Modifier.fillMaxWidth()
            .height(NuphosEdgeFadeDefaults.ComposerFadeBand)
            .background(Brush.verticalGradient(
                0.00f to canvas.copy(alpha = 0.00f),
                0.22f to canvas.copy(alpha = 0.10f),
                0.45f to canvas.copy(alpha = 0.32f),
                0.68f to canvas.copy(alpha = 0.65f),
                0.86f to canvas.copy(alpha = 0.90f),
                1.00f to canvas,
            ))
            .testTag("composer-fade-band"),
    )
}

/**
 * The space the bars over the content take, which a list adds to its `contentPadding` so the first and last
 * rows are not covered at rest (iOS's scroll edge insets). Zero where nothing floats over the content.
 */
val LocalNuphosChromeInsets = compositionLocalOf { PaddingValues(0.dp) }

/**
 * A Scaffold's content that runs under its top bar: it takes the scaffold's [padding] everywhere except the top,
 * where the bar's height goes to [LocalNuphosChromeInsets] for the list to add to its `contentPadding`.
 */
@Composable
fun NuphosScrollUnderColumn(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val direction = LocalLayoutDirection.current
    CompositionLocalProvider(LocalNuphosChromeInsets provides PaddingValues(top = padding.calculateTopPadding())) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(direction),
                    end = padding.calculateEndPadding(direction),
                    bottom = padding.calculateBottomPadding(),
                )
                .consumeWindowInsets(padding)
                .then(modifier),
            content = content,
        )
    }
}
