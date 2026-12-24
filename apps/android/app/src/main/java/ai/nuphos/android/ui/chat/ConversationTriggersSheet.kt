package ai.nuphos.android.ui.chat

import ai.nuphos.android.ui.components.M3eLoadingIndicator
import ai.nuphos.android.ui.components.NuphosSwitch
import ai.nuphos.android.ui.components.M3eSegmentedItems
import ai.nuphos.android.ui.components.NuphosFloatingAnchor
import ai.nuphos.android.ui.components.NuphosFloatingDialog
import ai.nuphos.android.ui.components.NuphosFloatingHeader
import ai.nuphos.android.ui.components.NuphosSecondaryButton
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.painterResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ai.nuphos.android.data.ConversationTrigger
import ai.nuphos.android.data.ConversationTriggersApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import ai.nuphos.android.R
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationTriggersSheet(
    token: String, team: String, session: String,
    /** Starts a message asking the agent to change a Trigger; without one, the details say to ask in the conversation. */
    onEdit: ((String) -> Unit)? = null,
    /** The Trigger whose details open as soon as it is read, as a post's card does (#6602). */
    opening: String? = null,
    anchorBoundsInScreen: Rect = Rect.Zero,
    onDismiss: () -> Unit,
) {
    var opened by remember(token, team, session) { mutableStateOf(opening) }
    var triggers by remember(token, team, session) { mutableStateOf<List<ConversationTrigger>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<Set<String>>(emptySet()) }
    var revision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val loadFailed = stringResource(R.string.chat_triggers_load_failed)
    val updateFailed = stringResource(R.string.chat_triggers_update_failed)
    suspend fun reload() {
        try {
            val requested = revision
            val rows = ConversationTriggersApi.list(token, team, session)
            if (requested != revision) return
            triggers = rows
            failure = null
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { failure = e.message ?: loadFailed }
        finally { loading = false }
    }
    LaunchedEffect(token, team, session) { while (true) { reload(); delay(30_000) } }
    val openedTrigger = triggers.firstOrNull { it.id == opened }
    NuphosFloatingDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("conversation-triggers-dialog"),
        anchorBoundsInScreen = anchorBoundsInScreen,
        anchorAlignment = NuphosFloatingAnchor.TopCenter,
        closeAlignment = NuphosFloatingAnchor.TopEnd,
        sourceIcon = { tint -> Icon(painterResource(R.drawable.ic_task_summary_clock), null, tint = tint) },
        closeContentDescription = stringResource(R.string.done),
        enableSwipeToDismiss = true,
        heightFraction = null,
        headerContent = {
            NuphosFloatingHeader(
                title = openedTrigger?.name ?: stringResource(R.string.chat_triggers_title),
                titleModifier = if (openedTrigger != null) Modifier.testTag("trigger-title") else Modifier,
                onBack = if (openedTrigger != null) ({ opened = null }) else null,
            )
        },
    ) { dialog ->
        BackHandler(enabled = openedTrigger != null) { opened = null }
        if (openedTrigger != null) {
            TriggerDetails(openedTrigger, onEdit = onEdit?.let { edit -> { draft -> edit(draft); dialog.dismiss() } })
        } else Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (loading) M3eLoadingIndicator()
            failure?.let { Text(it, Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.error) }
            if (!loading && triggers.isEmpty() && failure == null) {
                TriggerGroup {
                    Text(stringResource(R.string.chat_triggers_empty), style = MaterialTheme.typography.bodyMedium)
                }
            }
            M3eSegmentedItems(triggers.map { trigger ->
                {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // The row opens what the Trigger sends; the switch beside it stays a separate control.
                        Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { opened = trigger.id }.testTag("trigger-row-${trigger.id}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                            Text(trigger.name, style = MaterialTheme.typography.titleSmall)
                            Text(trigger.schedule, style = MaterialTheme.typography.bodySmall)
                            nextRunLabel(trigger)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        val enableLabel = stringResource(R.string.chat_trigger_enable, trigger.name)
                        NuphosSwitch(checked = trigger.enabled, enabled = trigger.canManage && trigger.id !in pending,
                            modifier = Modifier.semantics { contentDescription = enableLabel },
                            onCheckedChange = { enabled ->
                                if (trigger.id !in pending) {
                                    pending = pending + trigger.id
                                    scope.launch {
                                        try {
                                            ConversationTriggersApi.toggle(token, team, trigger.id, enabled)
                                            revision++
                                            reload()
                                        } catch (e: CancellationException) { throw e }
                                        catch (e: Exception) { failure = e.message ?: updateFailed }
                                        finally { pending = pending - trigger.id }
                                    }
                                }
                            })
                    }
                }
            })
            if (!loading) NuphosSecondaryButton(
                text = stringResource(R.string.chat_triggers_refresh),
                onClick = { scope.launch { reload() } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** When the Trigger runs next; none for an email or calendar Trigger, whose schedule line already names the event it waits for. */
@Composable
private fun nextRunLabel(trigger: ConversationTrigger): String? {
    val next = trigger.nextRunAt?.let { runCatching {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(Instant.parse(it))
    }.getOrNull() }
    return when {
        !trigger.enabled -> stringResource(R.string.chat_trigger_paused)
        next != null -> stringResource(R.string.chat_trigger_next_run, next)
        trigger.triggerType == "webhook" -> stringResource(R.string.chat_trigger_waiting_webhook)
        trigger.triggerType == "composio" -> null
        else -> stringResource(R.string.chat_trigger_no_upcoming_runs)
    }
}

/** What a Trigger sends and when; Edit hands a message for the agent to the composer, since the agent changes Triggers. */
@Composable
private fun TriggerDetails(trigger: ConversationTrigger, onEdit: ((String) -> Unit)?) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // A webhook Trigger sends what arrives, so it has no instruction to show.
        trigger.messageTemplate?.takeIf { it.isNotBlank() }?.let { instruction ->
            TriggerGroup {
                SelectionContainer {
                    Text(instruction, Modifier.testTag("trigger-instruction"), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        TriggerGroup {
            Text(trigger.schedule, style = MaterialTheme.typography.bodyMedium)
            nextRunLabel(trigger)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (onEdit != null) {
            val draft = stringResource(R.string.chat_trigger_edit_draft, trigger.name)
            NuphosSecondaryButton(
                text = stringResource(R.string.chat_trigger_edit),
                onClick = { onEdit(draft) },
                modifier = Modifier.fillMaxWidth().testTag("trigger-edit"),
            )
        } else {
            TriggerGroup {
                Text(stringResource(R.string.chat_trigger_ask_to_change), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TriggerGroup(content: @Composable ColumnScope.() -> Unit) {
    // Body text by default, so only the next-run line reads as secondary.
    Surface(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}
