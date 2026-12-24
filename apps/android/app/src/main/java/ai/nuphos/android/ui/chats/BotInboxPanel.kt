package ai.nuphos.android.ui.chats

import ai.nuphos.android.ui.components.NuphosIconButtonDefaults
import ai.nuphos.android.R
import ai.nuphos.android.model.AgentConversation
import ai.nuphos.android.session.AgentStore
import ai.nuphos.android.session.ChannelSession
import ai.nuphos.android.ui.chat.BotTaskRow
import ai.nuphos.android.ui.chat.SummaryNote
import ai.nuphos.android.ui.components.M3eSectionHeader
import ai.nuphos.android.ui.components.M3eSegmentedItems
import ai.nuphos.android.ui.components.NuphosFloatingAnchor
import ai.nuphos.android.ui.components.NuphosFloatingDialog
import ai.nuphos.android.ui.components.NuphosFloatingDialogDefaults
import ai.nuphos.android.ui.theme.LocalMuted
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope

/** What a Bot's capsule counts: its open questions and the Tasks still running. */
internal data class BotInboxCount(val questions: Int, val running: Int) {
    val total get() = questions + running
    val label get() = if (total > 99) "99+" else total.toString()

    companion object {
        val None = BotInboxCount(0, 0)

        /** A Task that waits is counted by its question, and an idle one not at all. */
        fun of(questions: Int, tasks: List<AgentStore.TaskState>) = BotInboxCount(questions, tasks.count { it == AgentStore.TaskState.Running })
    }
}

/** The panel's outline as it grows: the capsule's own at 0, the whole panel at 1. [pill] is in the panel's coordinates. */
internal fun inboxOutline(pill: Rect, panel: Size, grown: Float, corner: Float) =
    RoundRect(lerp(pill, panel.toRect(), grown), CornerRadius(lerp(pill.height / 2, corner, grown)))

/** How far a part has come within its share, [from] to [to], of the panel's growth. */
internal fun share(grown: Float, from: Float, to: Float) = ((grown - from) / (to - from)).coerceIn(0f, 1f)

/**
 * A Bot's inbox, hosted in the same anchored M3E [NuphosFloatingDialog] as Bot details and Task summary:
 * blooms elastically from the top-bar capsule's inbox button and collapses cleanly back into it on `×`,
 * scrim tap, system Back, or a vertical swipe.
 * [answers] outlives the panel, so an answer sent as it closes still arrives.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BotInboxPanel(
    session: ChannelSession,
    tasks: List<AgentConversation>,
    anchorBoundsInScreen: Rect,
    answers: CoroutineScope,
    allowed: () -> Boolean,
    onLink: (String) -> Unit,
    onOpenTask: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val connect = rememberQuestionConnect(session.open, allowed)
    val questions = session.questions
    // Answering the question in view brings the next one into its place.
    var index by rememberSaveable { mutableIntStateOf(0) }
    // Each question keeps its typed answer or form while another is in view.
    val drafts = rememberSaveableStateHolder()
    val at = index.coerceIn(0, questions.lastIndex.coerceAtLeast(0))

    LaunchedEffect(Unit) {
        // The composer under the panel gives up the keyboard.
        focus.clearFocus()
    }

    val title = stringResource(R.string.shell_page_inbox)
    val headerTitle = stringResource(if (questions.isEmpty()) R.string.shell_page_inbox else R.string.chat_summary_needs_input)
    val swipeUpThresholdPx = with(density) { 56.dp.toPx() }
    val flickUpVelocityPx = with(density) { 125.dp.toPx() }

    NuphosFloatingDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .semantics { paneTitle = title }
            .testTag("bot-inbox"),
        anchorBoundsInScreen = anchorBoundsInScreen,
        anchorAlignment = NuphosFloatingAnchor.TopCenter,
        closeAlignment = NuphosFloatingAnchor.TopEnd,
        showCloseButton = true,
        showHeader = true,
        enableSwipeToDismiss = true,
        heightFraction = null,
        closeContentDescription = stringResource(R.string.shell_close),
        closeTestTag = "bot-inbox-close",
        headerContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (questions.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = NuphosFloatingDialogDefaults.HeaderActionStartPadding),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PanelNavButton(Icons.Outlined.KeyboardArrowUp, R.string.chat_image_previous, "bot-inbox-previous", at > 0) { index = at - 1 }
                        PanelNavButton(Icons.Outlined.KeyboardArrowDown, R.string.chat_image_next, "bot-inbox-next", at < questions.lastIndex) { index = at + 1 }
                        Text(
                            "${at + 1}/${questions.size}",
                            modifier = Modifier.padding(start = 4.dp).testTag("bot-inbox-position"),
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalMuted.current,
                        )
                    }
                }
                Text(
                    headerTitle,
                    modifier = Modifier
                        .padding(horizontal = if (questions.size > 1) 128.dp else NuphosFloatingDialogDefaults.DefaultHeaderHeight)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) { dialog ->
        val scroll = rememberScrollState()
        var swipeUpAccum by remember { mutableFloatStateOf(0f) }
        val swipeUpState = rememberDraggableState { delta ->
            swipeUpAccum += delta
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!scroll.canScrollForward && !scroll.canScrollBackward) {
                        Modifier.draggable(
                            state = swipeUpState,
                            orientation = Orientation.Vertical,
                            onDragStarted = { swipeUpAccum = 0f },
                            onDragStopped = { velocity ->
                                if (velocity < -flickUpVelocityPx || swipeUpAccum < -swipeUpThresholdPx) {
                                    dialog.dismiss()
                                }
                                swipeUpAccum = 0f
                            },
                        )
                    } else Modifier,
                )
                .verticalScroll(scroll, enabled = scroll.canScrollForward || scroll.canScrollBackward)
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedContent(
                questions.getOrNull(at),
                contentKey = { it?.id },
                label = "bot-inbox-question",
                transitionSpec = {
                    val arrive = fadeIn(motion.fastEffectsSpec()) +
                        scaleIn(motion.fastSpatialSpec(), initialScale = 0.94f)
                    arrive togetherWith fadeOut(motion.fastEffectsSpec()) using null
                },
            ) { question ->
                if (question == null) {
                    M3eSegmentedItems(
                        listOf {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                SummaryNote(stringResource(R.string.chat_summary_no_questions))
                            }
                        },
                    )
                } else {
                    // The card shares the panel with the Tasks and the keyboard: dense text and pills on a 40dp touch target.
                    CompositionLocalProvider(
                        LocalDenseQuestions provides true,
                        LocalMinimumInteractiveComponentSize provides 40.dp,
                    ) {
                        ClearOfKeyboard {
                            drafts.SaveableStateProvider(question.id) {
                                BotQuestionCard(
                                    question,
                                    onOpen = {
                                        onDismiss()
                                        onLink(question.link(session.teamId))
                                    },
                                    onAnswer = { option -> if (allowed()) session.answer(question, option, answers) },
                                    onForm = { body -> if (allowed()) session.answer(question, body, answers) },
                                    showsFrom = question.sessionId != session.questionsBotId,
                                    onLink = onLink,
                                    failure = session.answerFailure(question),
                                    onConnect = { connect(question) },
                                    answersInPlace = true,
                                    lettered = true,
                                    onDismiss = { if (allowed()) session.dismiss(question, answers) },
                                )
                            }
                        }
                    }
                }
            }
            if (tasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3eSectionHeader(stringResource(R.string.chat_summary_children))
                    M3eSegmentedItems(
                        tasks.map { task ->
                            {
                                BotTaskRow(task) {
                                    if (allowed()) {
                                        onDismiss()
                                        onOpenTask(task.sessionId)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * A question whose answer is being typed: its last 76dp, the field with the card's edge and a gap under it, scroll clear
 * of the keyboard, where the field's own request stops flush with the panel's edge.
 */
@Composable
private fun ClearOfKeyboard(content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    var typing by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    val tail = with(LocalDensity.current) { 76.dp.toPx() }
    LaunchedEffect(typing, keyboard, size) {
        if (typing && keyboard > 0) requester.bringIntoView(Rect(0f, size.height - tail, size.width.toFloat(), size.height.toFloat()))
    }
    Box(Modifier.onSizeChanged { size = it }.onFocusChanged { typing = it.hasFocus }.bringIntoViewRequester(requester)) { content() }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PanelNavButton(icon: ImageVector, label: Int, tag: String, enabled: Boolean = true, onClick: () -> Unit) =
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.size(36.dp).testTag(tag),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = NuphosIconButtonDefaults.containerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(icon, stringResource(label), Modifier.size(18.dp))
    }
