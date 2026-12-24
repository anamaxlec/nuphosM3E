package ai.nuphos.android.ui.agent

import ai.nuphos.android.ui.components.NuphosFloatingSheet
import ai.nuphos.android.ui.components.ActionTone
import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.ui.components.M3eLinearProgress
import ai.nuphos.android.R
import ai.nuphos.android.data.*
import ai.nuphos.android.session.*
import ai.nuphos.android.ui.components.M3eSegmentedItems
import ai.nuphos.android.ui.components.NuphosTextField
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NewRuntimeSheet(store: NewRuntimeStore, setup: RuntimeSetupStore) {
    val runtime = store.runtime
    if (runtime != null) {
        RuntimeSetupSheet(setup, onDismiss = store::cancel, initialManaging = true,
            initialSignInRuntimeId = runtime.id, inventoryMode = true, devices = listOf(store.device),
            dismissEnabled = !store.busy, externalError = store.error, onConnected = store::complete)
    } else NuphosFloatingSheet(onDismissRequest = { if (!store.busy) store.cancel() }, dismissOnBackPress = !store.busy,
        containerColor = MaterialTheme.colorScheme.background) { dismiss ->
        RuntimePickerHeader(stringResource(R.string.new_runtime_title), onClose = { if (!store.busy) dismiss() })
        AnimatedContent(
            targetState = store.provider,
            transitionSpec = {
                val forward = targetState != null
                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { if (forward) it / 6 else -it / 6 })
                    .togetherWith(
                        fadeOut(tween(120, easing = FastOutLinearInEasing)) +
                            slideOutHorizontally(tween(140, easing = FastOutLinearInEasing)) { if (forward) -it / 6 else it / 6 },
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "new-runtime-step",
        ) { chosenProvider ->
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (chosenProvider == null) {
                    Text(store.device.label, style = MaterialTheme.typography.titleMedium)
                    M3eSegmentedItems(
                        NewRuntime.providers.map { provider ->
                            {
                                val action = store.action(provider)
                                Surface(
                                    onClick = { store.choose(provider) },
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth().testTag("new-runtime-provider-$provider"),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ai.nuphos.android.ui.components.RuntimeMark(provider, 30.dp)
                                        val label = inventoryProviderName(provider)
                                        Text(
                                            when {
                                                action is NewRuntime.Action.SignIn -> stringResource(R.string.new_runtime_sign_in, label)
                                                provider in NewRuntime.previews -> stringResource(R.string.new_runtime_preview, label)
                                                else -> label
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }
                            }
                        },
                    )
                } else {
                    Text(inventoryProviderName(chosenProvider), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.new_runtime_on_computer, store.device.label))
                    NuphosTextField(
                        value = store.name,
                        onValueChange = { if (store.canEditName) store.name = it },
                        enabled = store.canEditName,
                        label = stringResource(R.string.new_runtime_name),
                        singleLine = true,
                        isError = store.nameTaken,
                        supportingText = stringResource(if (store.nameTaken) R.string.new_runtime_name_taken else R.string.new_runtime_name_help),
                        modifier = Modifier.fillMaxWidth().testTag("new-runtime-name"),
                    )
                    NuphosActionButton(
                        tone = ActionTone.Primary,
                        onClick = store::create,
                        enabled = store.canCreate,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("new-runtime-continue"),
                    ) { Text(stringResource(R.string.agent_continue)) }
                }
                if (store.busy) M3eLinearProgress(Modifier.fillMaxWidth())
                store.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
