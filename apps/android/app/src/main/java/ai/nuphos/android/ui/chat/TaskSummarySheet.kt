package ai.nuphos.android.ui.chat

import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.ui.components.M3eLoadingIndicator
import ai.nuphos.android.ui.components.M3eSectionHeader
import ai.nuphos.android.ui.components.M3eSegmentedItems
import ai.nuphos.android.ui.components.NuphosFloatingHeader
import ai.nuphos.android.ui.components.NuphosFloatingAnchor
import ai.nuphos.android.ui.components.NuphosFloatingDialog
import ai.nuphos.android.ui.components.NuphosFloatingDialogScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import ai.nuphos.android.R
import ai.nuphos.android.data.ConversationTrigger
import ai.nuphos.android.data.ConversationTriggersApi
import ai.nuphos.android.data.JsonValue
import ai.nuphos.android.model.AgentConversation
import ai.nuphos.android.model.HistoryTime
import ai.nuphos.android.model.TransferUpload
import ai.nuphos.android.session.AgentStore
import ai.nuphos.android.ui.LocalAgentStore
import ai.nuphos.android.ui.components.RuntimeMark
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.CancellationException
import ai.nuphos.android.session.ChatSession
import ai.nuphos.android.session.OpenQuestions
import ai.nuphos.android.ui.chats.BotQuestionCard
import ai.nuphos.android.ui.chats.rememberQuestionConnect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import ai.nuphos.android.ui.theme.IosText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TaskSummarySheet(
    session: ChatSession,
    token: String,
    children: List<AgentConversation>,
    allowed: () -> Boolean,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
    /** A Bot's card: with one, this is the Bot's details, its dispatched Tasks listed right after its questions. */
    lead: (@Composable (NuphosFloatingDialogScope) -> Unit)? = null,
    /** Under Needs your input: what the Bot may use, as iOS `AgentSummaryPanel.access`. */
    access: (@Composable () -> Unit)? = null,
    /** Whether a trigger row opens the triggers to edit, and whether Bot details shows Triggers at all. */
    canManage: Boolean = true,
    /** Archives the Task and leaves it. With it, a Task's summary has iOS's Task actions card. */
    onArchive: (suspend () -> Unit)? = null,
    /** Screen-space bounds of the Task summary button or Bot capsule. */
    anchorBoundsInScreen: Rect = Rect.Zero,
    /** Source icon rendered at the anchor button before morphing into `×`. */
    anchorSourceIcon: (@Composable (Color) -> Unit)? = null,
) {
    val showsTriggers = lead == null || canManage
    val inbox = remember(session, token) { OpenQuestions(OpenQuestions.Api(token, session.teamId)) }
    val scope = rememberCoroutineScope()
    val connect = rememberQuestionConnect(inbox, allowed)
    var selectedId by remember(session) { mutableStateOf<String?>(null) }
    var attempted by remember(inbox) { mutableStateOf(false) }
    var triggers by remember(inbox) { mutableStateOf<List<ConversationTrigger>?>(null) }
    var triggersFailed by remember(inbox) { mutableStateOf(false) }
    var showTriggers by remember(inbox) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val childIds = remember(children) { children.mapTo(mutableSetOf()) { it.sessionId } }
    suspend fun refreshTriggers() {
        if (!allowed()) return
        try {
            triggers = ConversationTriggersApi.list(token, session.teamId, session.sessionId)
            triggersFailed = false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            triggersFailed = true
        }
    }
    // Needs your input, as the Inbox: a snoozed question waits on nobody till its time (#6542).
    val questions = inbox.waiting.filter { it.sessionId == session.sessionId || it.sessionId in childIds }
    val selected = questions.firstOrNull { it.id == selectedId }
    val snapshot = session.runtimeObservation?.snapshot
    val background = remember(snapshot) { taskSummaryBackground(snapshot) }
    var refreshing by remember(inbox) { mutableStateOf(false) }
    var archiving by remember(session) { mutableStateOf(false) }
    var archiveError by remember(session) { mutableStateOf<String?>(null) }
    val actionFailed = stringResource(R.string.chat_action_failed_retry)
    // What the sheet reads, as iOS's refresh(): the poll and a pull to refresh run the same pass.
    // Only an owner's Bot details asks for triggers, matching iOS `AgentSummaryPanel.refresh()`.
    val reads = listOfNotNull<suspend () -> Unit>(
        { inbox.refresh(); attempted = true },
        { session.refreshResources() },
        { session.refreshDownloads() },
        if (showsTriggers) ({ refreshTriggers() }) else null,
    ).toTypedArray()

    LaunchedEffect(inbox, allowed(), showsTriggers) { pollTaskSummary(allowed, *reads) }
    LaunchedEffect(selectedId, selected) {
        if (selectedId != null && selected == null) selectedId = null
    }
    if (showTriggers && allowed()) {
        ConversationTriggersSheet(token, session.teamId, session.sessionId) {
            showTriggers = false
            scope.launch { refreshTriggers() }
        }
    }
    val isTask = lead == null
    NuphosFloatingDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(if (isTask) "task-summary-dialog" else "bot-details-dialog"),
        anchorBoundsInScreen = anchorBoundsInScreen,
        anchorAlignment = if (isTask) NuphosFloatingAnchor.TopEnd else NuphosFloatingAnchor.TopCenter,
        sourceIcon = anchorSourceIcon,
        heightFraction = if (isTask) null else 0.94f,
        showCloseButton = isTask && selected == null,
        closeContentDescription = stringResource(R.string.chat_summary_close),
        showHeader = isTask || selected != null,
        // Task summaries use pull-to-refresh. Do not also close the window on the same drag.
        enableSwipeToDismiss = !isTask,
        headerContent = {
            NuphosFloatingHeader(
                title = stringResource(if (selected == null) R.string.chat_summary_title else R.string.chat_summary_question),
                titleModifier = Modifier.testTag("task-summary-title"),
                onBack = if (selected == null) null else ({ selectedId = null }),
                backDescription = stringResource(R.string.chat_summary_close_question),
            )
        },
    ) { dialogScope ->
        BackHandler(enabled = selected != null) { selectedId = null }
        PullToRefreshBox(isRefreshing = refreshing, modifier = if (isTask) Modifier.fillMaxWidth() else Modifier.fillMaxHeight(), onRefresh = {
            if (!refreshing) scope.launch {
                refreshing = true
                try { refreshTaskSummary(allowed, *reads) } finally { refreshing = false }
            }
        }) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = if (!isTask && selected == null) 12.dp else 4.dp,
                    bottom = 24.dp,
                ).testTag("task-summary"),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (selected != null) {
                key(selected.id) {
                    BotQuestionCard(
                        selected,
                        showsFrom = selected.sessionId != session.sessionId,
                        onOpen = { onOpen(selected.sessionId) },
                        onAnswer = { if (allowed()) inbox.answer(selected, it, scope) },
                        onForm = { if (allowed()) inbox.answer(selected, it, scope) },
                        failure = inbox.failures[selected.id],
                        onConnect = { connect(selected) },
                    )
                }
            } else {
                lead?.invoke(dialogScope)
                // Always shown for both Tasks and Bots, with "No questions waiting for you." when empty.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_needs_input))
                    when {
                        !inbox.loaded && !attempted -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                M3eLoadingIndicator(size = 24.dp)
                            }
                        })
                        !inbox.loaded -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(12.dp)) {
                                NuphosActionButton(onClick = { scope.launch { inbox.refresh() } }) {
                                    Text(stringResource(R.string.shell_retry))
                                }
                            }
                        })
                        questions.isEmpty() -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                SummaryNote(stringResource(R.string.chat_summary_no_questions))
                            }
                        })
                        else -> M3eSegmentedItems(questions.map { question ->
                            {
                                SummaryRow(
                                    question.request.question,
                                    question.title,
                                    rememberVectorPainter(Icons.AutoMirrored.Outlined.HelpOutline),
                                    Modifier.clickable { selectedId = question.id },
                                    failure = inbox.failures[question.id],
                                )
                            }
                        })
                    }
                }
                access?.invoke()
                // Task actions card (Archive) in pure M3E tonal style.
                if (lead == null && !session.isBot && onArchive != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_task_actions))
                    SummaryCard {
                        NuphosActionButton(
                            onClick = {
                                archiving = true
                                archiveError = null
                                scope.launch {
                                    try { onArchive() } catch (e: CancellationException) { throw e }
                                    catch (e: Exception) { archiveError = e.message ?: actionFailed }
                                    finally { archiving = false }
                                }
                            },
                            enabled = taskSummaryCanArchive(session.isArchived, session.canArchive) && !archiving,
                            modifier = Modifier.heightIn(min = 40.dp).testTag("task-summary-archive"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Icon(painterResource(R.drawable.task_archived), null, Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.chat_menu_archive), style = IosText.footnote, fontWeight = FontWeight.Medium)
                        }
                        archiveError?.let { Text(it, Modifier.testTag("task-summary-archive-error"), style = IosText.caption, color = MaterialTheme.colorScheme.error) }
                    }
                }
                if (background.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_background))
                    M3eSegmentedItems(background.map { work ->
                        {
                            key(work.id) {
                                var expanded by remember { mutableStateOf(false) }
                                Column(Modifier.fillMaxWidth()) {
                                    SummaryRow(work.title ?: stringResource(R.string.chat_summary_command), stringResource(R.string.chat_summary_running),
                                        painterResource(R.drawable.dock_lucide_terminal), Modifier.clickable { expanded = !expanded }) {
                                        Icon(painterResource(R.drawable.chat_lucide_chevron_right), null,
                                            Modifier.size(14.dp).rotate(if (expanded) 90f else 0f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (expanded) {
                                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (work.output.isEmpty()) {
                                                SummaryNote(stringResource(R.string.chat_summary_running))
                                            } else {
                                                if (work.outputTruncated) SummaryNote(stringResource(R.string.chat_summary_output_truncated))
                                                SelectionContainer {
                                                    Text(work.output, fontFamily = FontFamily.Monospace, style = IosText.caption)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    })
                }
                val changes = if (lead == null) session.linkedResources.resources.filter { it.supported } else emptyList()
                if (changes.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_changes))
                    M3eSegmentedItems(changes.map { change ->
                        {
                            val url = change.safeUrl
                            SummaryRow(change.title, "${change.chip} · ${change.state}", painterResource(R.drawable.ic_task_summary_git_pull_request),
                                Modifier.clickable(enabled = url != null) {
                                    if (allowed() && url != null) runCatching { uriHandler.openUri(url) }
                                })
                        }
                    })
                }
                if (children.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_children))
                    M3eSegmentedItems(children.map { child ->
                        {
                            if (lead != null) BotTaskRow(child) { if (allowed()) onOpen(child.sessionId) }
                            else {
                                val asked = questions.firstOrNull { it.sessionId == child.sessionId }
                                val status = when {
                                    asked != null -> questionLine(asked.request.question) ?: stringResource(R.string.chat_summary_needs_input)
                                    child.activeRun != null && child.activeRun != JsonValue.Null -> stringResource(R.string.chat_summary_running)
                                    else -> stringResource(R.string.chat_summary_idle)
                                }
                                val waiting = asked?.let { @Composable { Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { WaitingDot() } } }
                                SummaryRow(child.displayTitle, status, painterResource(R.drawable.ic_task_summary_layers),
                                    Modifier.clickable { if (allowed()) onOpen(child.sessionId) }.testTag("summary-task"), trailing = waiting)
                            }
                        }
                    })
                }
                val files = if (session.canReadDownloads) session.downloads else emptyList()
                if (files.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_files))
                    SummaryCard {
                        files.forEach { group ->
                            key(group.groupId) {
                                val canDownload = { allowed() && session.canReadDownloads }
                                TransferCard(
                                    TransferUpload(group.groupId, group.files.map { it.fileName }),
                                    { session.transferGroup(group.groupId) },
                                    canDownload(),
                                    canDownload,
                                    compact = true,
                                )
                            }
                        }
                    }
                }
                val listedTriggers = triggers
                if (showsTriggers) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_triggers))
                    when {
                        triggersFailed && listedTriggers.isNullOrEmpty() -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(12.dp)) {
                                NuphosActionButton(onClick = { scope.launch { refreshTriggers() } }) { Text(stringResource(R.string.shell_retry)) }
                            }
                        })
                        listedTriggers == null -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                M3eLoadingIndicator(size = 24.dp)
                            }
                        })
                        listedTriggers.isEmpty() -> M3eSegmentedItems(listOf {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                SummaryNote(stringResource(
                                    if (lead != null) R.string.chat_bot_details_no_triggers else R.string.chat_summary_no_triggers))
                            }
                        })
                        else -> M3eSegmentedItems(listedTriggers.map { trigger ->
                            {
                                SummaryRow(trigger.name,
                                    if (trigger.enabled) trigger.schedule else stringResource(R.string.chat_summary_paused),
                                    painterResource(R.drawable.ic_task_summary_clock),
                                    Modifier.clickable(enabled = canManage) { if (allowed()) showTriggers = true })
                            }
                        })
                    }
                }
                if (taskSummaryIsEmpty(lead != null, inbox.loaded, listedTriggers, triggersFailed, questions, background, changes, children, files)) {
                    SummaryEmpty()
                }
            }
        }
        }
    }
}

/** M3E segmented row inside a Task/Bot detail panel: 18dp leading mark, medium title + caption, 16dp horizontal padding. */
@Composable
private fun SummaryRow(
    title: String, subtitle: String, icon: Painter, modifier: Modifier = Modifier, failure: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = IosText.subheadline.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotEmpty()) Text(subtitle, style = IosText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (failure != null) Text(failure, style = IosText.caption, color = MaterialTheme.colorScheme.error)
    }
    if (trailing != null) Box(Modifier.align(Alignment.CenterVertically)) { trailing() }
}

/** A card's title: iOS's 15sp semibold. */
@Composable
internal fun SectionTitle(@StringRes title: Int) =
    Text(stringResource(title), style = IosText.subheadline.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)

/** A card's plain line, in the panel's 13sp footnote and body colour. */
@Composable
internal fun SummaryNote(text: String) = Text(text, style = IosText.footnote, color = MaterialTheme.colorScheme.onSurfaceVariant)

/**
 * Restrained M3E empty-state card aligned with the Task summary's grouped cards:
 * soft circular tonal icon platter, calm title hierarchy, comfortable margins and centered wrap.
 */
@Composable
private fun SummaryEmpty() = Surface(
    modifier = Modifier
        .fillMaxWidth()
        .padding(top = 2.dp)
        .testTag("task-summary-empty"),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_task_summary_layers),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.chat_summary_empty_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.chat_summary_empty_body),
            modifier = Modifier.widthIn(max = 260.dp),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Borderless M3E tonal card (`24.dp` corners, `surfaceContainer`, `0.dp` shadow) used inside
 * Bot details and Task summary panels.
 */
@Composable
internal fun SummaryCard(
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    spacing: androidx.compose.ui.unit.Dp = 12.dp,
    overlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("summary-card"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        if (overlay == null) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = horizontalAlignment,
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content,
            )
        } else {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = horizontalAlignment,
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = content,
                )
                overlay()
            }
        }
    }
}

/** A question's first line with words on it, as a Task's row says what it is waiting on; null when it has none. */
internal fun questionLine(question: String): String? =
    question.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }

/** A Task waiting on the viewer: a dot that reads "Needs your input", whatever the row's words say. */
@Composable
private fun WaitingDot() {
    val needsInput = stringResource(R.string.chat_summary_needs_input)
    Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape).semantics { contentDescription = needsInput })
}

/** A Task a Bot dispatched, styled as a borderless M3E segmented list row with no trailing chevron. */
@Composable
internal fun BotTaskRow(task: AgentConversation, onClick: () -> Unit) {
    val state = LocalAgentStore.current.taskState(task)
    val needsInput = stringResource(R.string.chat_summary_needs_input)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("bot-task-row"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            RuntimeMark(task.agentRuntime, 18.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(task.displayTitle, style = IosText.subheadline.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (state) {
                    AgentStore.TaskState.Waiting -> task.waitingOn?.let { questionLine(it.question) } ?: needsInput
                    AgentStore.TaskState.Running -> stringResource(R.string.chat_summary_running)
                    AgentStore.TaskState.Idle -> stringResource(R.string.chat_summary_idle_since, HistoryTime.format(task.lastActiveAt))
                },
                style = IosText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("bot-task-status"),
            )
        }
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            when (state) {
                AgentStore.TaskState.Waiting -> WaitingDot()
                AgentStore.TaskState.Running -> M3eLoadingIndicator(size = 16.dp, color = MaterialTheme.colorScheme.tertiary)
                AgentStore.TaskState.Idle -> {}
            }
        }
    }
}

internal data class TaskSummaryWork(
    val id: String,
    val title: String?,
    val output: String = "",
    val outputTruncated: Boolean = false,
)

private const val MAX_SUMMARY_OUTPUT = 6_000

internal fun taskSummaryBackground(snapshot: JsonValue?): List<TaskSummaryWork> {
    val terminals = snapshot?.get("tools")?.arrayValue.orEmpty().mapNotNull { tool ->
        val terminal = tool["terminal"] ?: return@mapNotNull null
        if (terminal["status"]?.stringValue != "running") return@mapNotNull null
        val id = tool["id"]?.stringValue ?: return@mapNotNull null
        val output = terminal["output"]?.stringValue.orEmpty()
        var start = (output.length - MAX_SUMMARY_OUTPUT).coerceAtLeast(0)
        if (start > 0 && output[start].isLowSurrogate()) start++
        TaskSummaryWork(id, terminal["command"]?.stringValue, output.substring(start), outputTruncated = start > 0)
    }
    val listed = terminals.mapTo(mutableSetOf()) { it.id }
    val finished = setOf("completed", "failed", "cancelled", "stopped")
    val tasks = snapshot?.get("asyncTasks")?.objectValue.orEmpty().toSortedMap().mapNotNull { (key, task) ->
        if (task["state"]?.stringValue in finished || task["toolCallId"]?.stringValue in listed) return@mapNotNull null
        TaskSummaryWork(task["id"]?.stringValue ?: key, task["name"]?.stringValue ?: key)
    }
    return (terminals + tasks).distinctBy { it.id }
}

/** One pass over the sheet's reads, in order, stopping when access goes. False when it stopped early. */
internal suspend fun refreshTaskSummary(allowed: () -> Boolean, vararg reads: suspend () -> Unit): Boolean {
    for (read in reads) {
        if (!allowed()) return false
        read()
    }
    return true
}

internal suspend fun pollTaskSummary(allowed: () -> Boolean, vararg reads: suspend () -> Unit) {
    while (allowed()) {
        if (!refreshTaskSummary(allowed, *reads)) return
        delay(20_000)
    }
}

/** iOS disables Archive on a Task that is archived already, or that this member may not archive. */
internal fun taskSummaryCanArchive(archived: Boolean, canArchive: Boolean) = !archived && canArchive

/**
 * iOS's "Nothing here yet": a Task's summary whose reads have answered and found nothing to list.
 * [triggers] is null until they are read. A Bot's details never show it.
 */
internal fun taskSummaryIsEmpty(
    botDetails: Boolean, questionsLoaded: Boolean, triggers: List<*>?, triggersFailed: Boolean, vararg content: Collection<*>,
) = !botDetails && questionsLoaded && triggers != null && triggers.isEmpty() && !triggersFailed && content.all { it.isEmpty() }
