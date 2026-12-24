package ai.nuphos.android.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Native Material 3 Expressive morphing [LoadingIndicator] replacing legacy spinners across the app. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3eLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    LoadingIndicator(
        modifier = modifier.size(size),
        color = color,
    )
}

/** Expressive morphing loading indicator in a compact `24.dp` slot. */
@Composable
internal fun NuphosSpinner(modifier: Modifier = Modifier) {
    M3eLoadingIndicator(
        modifier = modifier,
        size = 24.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Keep measured download progress determinate. Other operations have no reported fraction. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3eLinearProgress(modifier: Modifier = Modifier, progress: (() -> Float)? = null) {
    if (progress == null) LinearWavyProgressIndicator(modifier = modifier)
    else LinearWavyProgressIndicator(progress = progress, modifier = modifier)
}
