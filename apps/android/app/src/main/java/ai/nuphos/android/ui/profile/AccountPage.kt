package ai.nuphos.android.ui.profile

import ai.nuphos.android.ui.components.NuphosFloatingSheet
import ai.nuphos.android.ui.components.NuphosIconButtonDefaults
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import ai.nuphos.android.ui.components.NuphosBackButton
import ai.nuphos.android.ui.components.NuphosSheetHeader
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * The Account sheet (M3E `profile_shell`): `28.dp` top corners, `surfaceContainerLow` container,
 * no drag handle, and a `44.dp` borderless `tonal-circle` close button (`surfaceContainerHigh`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountSheet(onDismiss: () -> Unit, content: @Composable (close: () -> Unit) -> Unit) {
    NuphosFloatingSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("account-sheet"),
        heightFraction = 0.94f,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) { dismiss ->
        Box(Modifier.fillMaxSize()) {
            content { dismiss() }
        }
    }
}

/**
 * A page pushed over the one below it inside [AccountSheet].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PushedPage(
    title: String,
    onBack: () -> Unit,
    root: Boolean = false,
    titleTag: String = "account-page-title",
    backTag: String = "account-page-back",
    /** The root page's X, for a sheet other than Account. */
    closeLabel: String = stringResource(R.string.profile_close_account),
    /** False when the host (a floating dialog) already draws the title and close control. */
    showHeader: Boolean = true,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The sheet itself handles back for its root page (it animates closed).
    if (!root) BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxSize()) {
            if (showHeader) NuphosSheetHeader(
                title = title,
                titleModifier = Modifier.testTag(titleTag),
                leading = {
                    if (root) {
                        // Exported profile_shell closeStyle: 44dp borderless tonal-circle (surfaceContainerHigh), 17dp icon.
                        FilledTonalIconButton(
                            onClick = onBack,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(44.dp).testTag(backTag),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = NuphosIconButtonDefaults.containerColor(),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.dock_lucide_x),
                                contentDescription = closeLabel,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    } else {
                        NuphosBackButton(onClick = onBack, contentDescription = stringResource(R.string.chats_back), modifier = Modifier.testTag(backTag))
                    }
                },
                actions = { actions?.invoke() },
            )
            content()
        }
    }
}
