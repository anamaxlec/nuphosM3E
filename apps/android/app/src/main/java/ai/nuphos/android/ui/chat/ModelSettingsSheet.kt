package ai.nuphos.android.ui.chat

import ai.nuphos.android.ui.components.NuphosFloatingSheet
import ai.nuphos.android.ui.components.NuphosButtonDefaults
import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.ui.components.M3eLinearProgress
import ai.nuphos.android.ui.components.NuphosRadioButton
import ai.nuphos.android.ui.components.M3eSegmentedItems
import ai.nuphos.android.ui.components.M3eSectionHeader
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import ai.nuphos.android.ui.components.NuphosSheetHeader
import ai.nuphos.android.ui.components.outsetHorizontally
import ai.nuphos.android.ui.components.NuphosSheetTextAction
import ai.nuphos.android.R
import androidx.compose.ui.res.stringResource
import ai.nuphos.android.session.ModelSettingsStore
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** What happens to changes not applied yet, or null when there are none. The composer's Model row says the same. */
@Composable
internal fun pendingModelSettingsNotice(store: ModelSettingsStore): String? = when {
    store.pending.isEmpty() -> null
    store.error != null -> stringResource(R.string.composer_changes_not_applied)
    store.isPreview -> stringResource(R.string.composer_updating_model)
    else -> stringResource(R.string.composer_changes_after_reply)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSettingsSheet(store: ModelSettingsStore, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(store) { store.refresh() }
    NuphosFloatingSheet(onDismissRequest = onDismiss) { dismiss ->
        val onDismiss = dismiss

        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NuphosSheetHeader(stringResource(R.string.composer_model), modifier = Modifier.outsetHorizontally(24.dp), actions = { NuphosSheetTextAction(stringResource(R.string.done), onDismiss, emphasized = true) })
            if (store.loading || store.saving) M3eLinearProgress(Modifier.fillMaxWidth())
            if (store.pending.isNotEmpty()) {
                Text(pendingModelSettingsNotice(store).orEmpty(), style = MaterialTheme.typography.bodySmall)
                NuphosActionButton(contentPadding = NuphosButtonDefaults.CompactPadding, onClick = store::cancelPending, enabled = !store.saving) { Text(stringResource(R.string.composer_cancel_pending)) }
            }
            store.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (store.error != null || store.config?.options.isNullOrEmpty()) {
                NuphosActionButton(contentPadding = NuphosButtonDefaults.CompactPadding, onClick = { scope.launch { store.refresh() } }, enabled = !store.loading && !store.saving) { Text(stringResource(R.string.try_again)) }
            }
            when (store.config?.status) {
                "offline" -> Text(stringResource(R.string.composer_runtime_offline))
                "unsupported" -> Text(stringResource(R.string.composer_runtime_no_model))
                "busy" -> if (store.pending.isEmpty()) Text(stringResource(R.string.composer_changes_after_reply))
            }
            store.config?.options?.forEach { option ->
                M3eSectionHeader(option.name)
                M3eSegmentedItems(
                    modifier = Modifier.selectableGroup(),
                    items = option.visibleChoices.map { choice ->
                        {
                            val selected = (store.pending[option.id] ?: option.currentValue) == choice.value
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    .selectable(selected, enabled = store.canEdit, role = Role.RadioButton) {
                                        scope.launch { store.select(option.id, choice.value) }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                NuphosRadioButton(selected, onClick = null, enabled = store.canEdit)
                                Column(Modifier.weight(1f)) {
                                    Text(choice.name, style = MaterialTheme.typography.bodyLarge)
                                    choice.description?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
