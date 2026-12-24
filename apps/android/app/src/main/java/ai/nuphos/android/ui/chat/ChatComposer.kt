package ai.nuphos.android.ui.chat

import ai.nuphos.android.ui.components.NuphosAlertDialog
import ai.nuphos.android.ui.components.NuphosDialogButton
import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.theme.LocalMuted
import ai.nuphos.android.ui.theme.NuphosMotion
import androidx.compose.foundation.border
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

import android.Manifest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.rememberUpdatedState
import ai.nuphos.android.voice.*

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.State
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.lerp
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.lifecycle.compose.LifecycleEventEffect
import ai.nuphos.android.ui.components.NuphosMenu
import ai.nuphos.android.ui.components.NuphosMenuDivider
import ai.nuphos.android.ui.components.NuphosMenuItem
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import kotlinx.coroutines.Job
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ai.nuphos.android.model.ComposerAttachment
import ai.nuphos.android.model.ComposerSubmission
import ai.nuphos.android.model.CredentialSelection
import ai.nuphos.android.model.PermissionMode
import ai.nuphos.android.ui.components.AgentAvatar
import ai.nuphos.android.session.RuntimeSelections
import ai.nuphos.android.ui.LocalAgentStore
import ai.nuphos.android.ui.agent.ComposerSettingsChip
import ai.nuphos.android.ui.agent.agentRuntimeLabel
import ai.nuphos.android.ui.components.NuphosPopover
import ai.nuphos.android.ui.components.NuphosPopoverPickerRow
import ai.nuphos.android.ui.components.NuphosPopoverRow
import java.io.ByteArrayOutputStream
import ai.nuphos.android.ui.chats.VideoFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import ai.nuphos.android.data.AttachmentTransfers
import ai.nuphos.android.data.AttachmentRetention
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.InputStream
import java.io.FilterInputStream
import kotlin.math.abs

/**
 * A send [ChatComposer] runs once per request, to [send] instead of its own `onSend` (#5751).
 * Every outcome other than [send] accepting it ends in [refused], so the requester can try again.
 */
class SendRequest(val refused: () -> Unit = {}, val send: (ComposerSubmission) -> Boolean)

/** Bottom dock spacing for [ChatComposer]: matches [HomeChromeMetrics.TAB_BAR_SCREEN_OFFSET] at rest and tightens above the IME. */
internal object ComposerDockMetrics {
    const val BOTTOM_CLOSED_DP = 16
    const val BOTTOM_IME_OPEN_DP = 8
    fun bottomPadding(imeVisible: Boolean, closedPadding: Dp = BOTTOM_CLOSED_DP.dp): Dp =
        if (imeVisible) BOTTOM_IME_OPEN_DP.dp else closedPadding
}

/**
 * Collapsed this is a single-line capsule; once focused (or holding
 * text/attachments) it shows a full-width editor above a separate toolbar.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatComposer(
    isStreaming: Boolean,
    onSend: (ComposerSubmission) -> Boolean,
    canSubmit: Boolean = true,
    sendQueues: Boolean = false,
    /** A native runtime's turn is running. iOS folds this into `isStreaming`; here that stays the transport's stream. */
    runtimeTurnActive: Boolean = false,
    /** The running turn takes a message as it is, as iOS `sendsDuringTurn`: a native runtime that isn't queueing. */
    sendsDuringTurn: Boolean = false,
    /** The running turn takes messages mid-flight, as iOS `canSteer`. */
    canSteer: Boolean = false,
    recalledFiles: List<ComposerAttachment> = emptyList(),
    onRecalledFilesRestored: () -> Unit = {},
    draft: ai.nuphos.android.session.ComposerDrafts.Lease? = null,
    mentions: SessionMentionSource? = null,
    devices: DeviceMentionSource? = null,
    /** The agent's own commands, offered when `/` starts a word, as Desktop's `/` menu. */
    slashCommands: List<AgentCommand> = emptyList(),
    draftingEnabled: Boolean = true,
    rejectedSubmission: ComposerSubmission? = null,
    promptSuggestion: () -> String? = { null },
    onRejectedRestored: () -> Unit = {},
    /** A share sent here: taken in once, above any draft, as iOS does. */
    sharedSubmission: ComposerSubmission? = null,
    onSharedTaken: () -> Unit = {},
    onStop: (() -> Unit)? = null,
    /** A native runtime's turn isn't a stream here, but [onStop] still ends it. */
    stopsRuntimeTurn: Boolean = false,
    showControls: Boolean = false,
    taskComposer: Boolean = false,
    selection: CredentialSelection? = null,
    onSelectionChange: ((CredentialSelection) -> Unit)? = null,
    mode: PermissionMode? = null,
    onModeChange: ((PermissionMode) -> Unit)? = null,
    /** A Task under a Bot uses the Bot's credentials, computers and permission mode, so it offers none. */
    followsBot: Boolean = false,
    agent: RuntimeSelections.Selection? = null,
    agentEnabled: Boolean = true,
    modelSettings: ai.nuphos.android.session.ModelSettingsStore? = null,
    agentProvider: String? = null,
    agentLabel: String? = null,
    agentDescription: String? = null,
    agentQuota: ai.nuphos.android.data.RuntimeQuota? = null,
    onChooseAgent: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Who the message goes to, e.g. "Message #release-planning" in a chat. */
    placeholder: String? = null,
    bottomPadding: Dp = ComposerDockMetrics.BOTTOM_CLOSED_DP.dp,
    /** Each change raises the keyboard, as choosing to reply does. */
    focusRequest: Int = 0,
    /** Each new nonzero value starts voice input once, as the system assist gesture asks for. */
    voiceRequest: Long = 0,
    autoFocus: Boolean = false,
    /**
     * Each new request hands what is in the composer to its own handler, through the same
     * checks as the send button, without needing [canSubmit]: a share moving to a Bot's chat (#5751).
     */
    sendRequest: SendRequest? = null,
    /** Starts a live voice call in this 1:1 Bot chat; with nothing typed, the send button becomes the call button (iOS `onStartCall`). */
    onStartCall: (() -> Unit)? = null,
    /** Why the call button is off (the Bot is offline), read as its hint; null when a call can start. */
    callDisabledReason: String? = null,
) {
    val store = LocalAgentStore.current
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val incomingShares = (context.applicationContext as ai.nuphos.android.NuphosApplication).incomingShares
    val scope = rememberCoroutineScope()
    val shareReady by incomingShares.ready.collectAsState()
    val shareRevision by incomingShares.revision.collectAsState()
    val storageError by incomingShares.persistenceError.collectAsState()
    // Reading the projection revision makes restored/committed text observable without any disk access.
    @Suppress("UNUSED_VARIABLE") val observedShareRevision = shareRevision
    val effectiveDraftingEnabled = draftingEnabled && shareReady && (draft == null || incomingShares.isBound(draft.key.accountId))
    // A turn is ahead of what is typed: one is running, or the send would wait in the queue.
    val turnAhead = effectiveDraftingEnabled && (isStreaming || runtimeTurnActive || sendQueues)
    val prompt = ComposerPrompt.current(turnAhead, sendsDuringTurn)
    var savingSend by remember { mutableStateOf(false) }
    var showAttachMenu by remember(draft) { mutableStateOf(false) }
    // Prevents an outside-touch dismissal on the `+` button itself from immediately reopening the non-focusable menu on ACTION_UP.
    var attachMenuDismissedAt by remember(draft) { mutableLongStateOf(0L) }
    val latestSendAllowed by rememberUpdatedState(effectiveDraftingEnabled && canSubmit)
    val latestDraftingEnabled by rememberUpdatedState(effectiveDraftingEnabled)
    val latestSendKey by rememberUpdatedState(draft?.key)
    val latestOnSend by rememberUpdatedState(onSend)
    var showComputers by remember(draft, store.workspaceRevision) { mutableStateOf(false) }
    var showModel by remember(modelSettings) { mutableStateOf(false) }
    var showSettings by remember(draft, showControls, store.workspaceRevision) { mutableStateOf(false) }
    var settingsHandoff by remember(draft, showControls, store.workspaceRevision) { mutableStateOf(false) }
    // As the `+` menu's: an outside-touch dismissal on the settings chip itself must not reopen the popover.
    var settingsDismissedAt by remember(draft) { mutableLongStateOf(0L) }
    // A settings row that opens a sheet (runtime, model, credentials, computers) while typing: the sheet's own
    // window holds the keyboard while it is up, so the field keeps its focus and gets the keyboard back after.
    var restoreImeAfterSheet by remember(draft) { mutableStateOf(false) }
    var picking by remember(draft) { mutableStateOf(false) }
    var pickerError by remember(draft) { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }
    var localText by remember(draft) { mutableStateOf("") }
    val fieldState = remember(draft, effectiveDraftingEnabled) {
        val initial = if (effectiveDraftingEnabled) draft?.let { incomingShares.text(it.key) ?: it.text } ?: localText else ""
        TextFieldState(initial, TextRange(initial.length))
    }
    val text = fieldState.text.toString()
    // Where the `/` menu was closed with Back; it stays closed until that `/` goes or the text is replaced.
    var slashDismissedAt by remember(draft) { mutableIntStateOf(-1) }
    fun updateText(value: String) {
        if (!effectiveDraftingEnabled || savingSend) return
        try { draft?.key?.let { incomingShares.writeText(it, value) } }
        catch (_: Exception) { pickerError = resources.getString(R.string.composer_draft_save_failed); return }
        fieldState.edit {
            replace(0, length, value)
            this.selection = TextRange(value.length)
        }
        slashDismissedAt = -1
        if (draft != null) draft.write(value) else localText = value
    }
    val externalText = if (effectiveDraftingEnabled) draft?.let { incomingShares.text(it.key) ?: it.text } ?: localText else ""
    LaunchedEffect(draft, externalText) {
        if (effectiveDraftingEnabled && draft != null && incomingShares.text(draft.key) != null) draft.write(externalText)
        if (externalText != fieldState.text.toString()) {
            fieldState.edit {
                replace(0, length, externalText)
                this.selection = TextRange(externalText.length)
            }
            slashDismissedAt = -1
        }
    }
    val fieldValue = TextFieldValue(text, fieldState.selection)
    var dismissedAt by remember(draft, mentions?.teamId) { mutableIntStateOf(-1) }
    // The `@Title`s picked into the draft, and the links they are sent as.
    val mentionLinks = remember(draft, mentions?.teamId) { mutableStateMapOf<String, String>() }
    val mentionQuery = if (effectiveDraftingEnabled && focused && mentions != null) SessionMention.query(fieldValue) else null
    val activeMention = mentionQuery?.takeUnless { text.lastIndexOf('@') == dismissedAt }
    // What `@` offers is listed whenever the composer is focused, so every
    // `@` opens on it at once and typing only filters it (#3739).
    var listedSessions by remember(mentions) { mutableStateOf<List<ai.nuphos.android.model.AgentConversation>?>(null) }
    LaunchedEffect(mentions, focused) {
        val source = mentions?.takeIf { focused } ?: return@LaunchedEffect
        try {
            listedSessions = source.list()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A failed refresh keeps what was listed.
        }
    }
    val mentionRows = if (activeMention == null || mentions == null) emptyList()
    else SessionMention.results(listedSessions.orEmpty(), mentions, activeMention)
    var listedDevices by remember(devices, mentions?.teamId) { mutableStateOf<List<ai.nuphos.android.model.CredentialCatalog.Item>?>(null) }
    var devicePickFailed by remember(activeMention, draft, devices) { mutableStateOf(false) }
    LaunchedEffect(devices, mentions?.teamId, focused) {
        if (!focused || devices == null || devices.teamId != mentions?.teamId) return@LaunchedEffect
        try {
            listedDevices = devices.load()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A failed refresh keeps what was listed.
        }
    }
    val deviceRows = listedDevices.orEmpty()
    // The `/` menu: the agent's commands matching what follows a `/` at the caret.
    val slashQuery = if (effectiveDraftingEnabled && focused && slashCommands.isNotEmpty()) SlashCommands.query(fieldValue) else null
    val activeSlash = slashQuery?.takeUnless { text.lastIndexOf('/') == slashDismissedAt || activeMention != null }
    val slashRows = activeSlash?.let { SlashCommands.matches(slashCommands, it) }.orEmpty()
    val attachments = remember(draft, effectiveDraftingEnabled) {
        mutableStateListOf<ComposerAttachment>().apply { if (effectiveDraftingEnabled) draft?.key?.let { addAll(incomingShares.attachments(it)) } }
    }
    var attachmentJob by remember(draft) { mutableStateOf<Job?>(null) }
    DisposableEffect(draft, attachments) {
        onDispose {
            attachmentJob?.cancel()
            // Successful Send clears this list after ownership moves to the session.
            val abandoned = attachments.toList()
            attachments.clear()
            incomingShares.releaseLater(abandoned)
        }
    }
    var menu by remember { mutableStateOf(false) }
    var showAgentUsage by remember { mutableStateOf(false) }
    var showIam by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val fieldFocus = remember { FocusRequester() }
    // Only a new request focuses: a chat reopened after a reply starts with a nonzero one.
    val firstFocusRequest = remember { focusRequest }
    var initiallyFocused by remember { mutableStateOf(false) }
    LaunchedEffect(autoFocus, effectiveDraftingEnabled) {
        if (autoFocus && effectiveDraftingEnabled && !initiallyFocused) {
            androidx.compose.runtime.withFrameNanos { }
            runCatching { fieldFocus.requestFocus() }
            initiallyFocused = true
        }
    }
    // Not attached while dictating; then there is nothing to focus.
    LaunchedEffect(focusRequest) { if (focusRequest != firstFocusRequest) runCatching { fieldFocus.requestFocus() } }
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val injectedVoice = LocalVoiceServices.current
    val voiceServices = remember(context, injectedVoice) { injectedVoice ?: deviceVoiceServices(context) }
    val latestText by rememberUpdatedState(text)
    val latestWrite by rememberUpdatedState<(String) -> Boolean> { words ->
        if (!effectiveDraftingEnabled || savingSend) false else {
            val appended = appendDictation(latestText, words)
            updateText(appended)
            fieldState.text.toString() == appended
        }
    }
    val voiceAuth = ai.nuphos.android.ui.LocalAuthSession.current
    val voiceToken = voiceAuth.token.orEmpty()
    val voiceAccount = voiceAuth.user?.id
    val voiceTeam = draft?.key?.teamId ?: store.selectedTeam?.id
    val voiceConsentRevision = ai.nuphos.android.session.AiAccess.revision
    val latestVoiceAllowed by rememberUpdatedState(effectiveDraftingEnabled)
    val voice = remember(draft, voiceServices, voiceToken, voiceAccount, voiceTeam,
        voiceAuth.generation, store.workspaceRevision, voiceConsentRevision) {
        val authGeneration = voiceAuth.generation
        val workspaceRevision = store.workspaceRevision
        fun current() = latestVoiceAllowed && voiceToken.isNotBlank() && voiceAccount != null && voiceTeam != null &&
            voiceAuth.token == voiceToken && voiceAuth.generation == authGeneration && voiceAuth.user?.id == voiceAccount &&
            store.workspaceRevision == workspaceRevision && store.selectedTeam?.id == voiceTeam &&
            ai.nuphos.android.session.AiAccess.allows(voiceToken) &&
            (draft == null || draft.key.accountId == voiceAccount)
        val access = ai.nuphos.android.voice.VoiceAccess(voiceToken, voiceTeam.orEmpty(), ::current,
            unauthorized = { if (current()) voiceAuth.signOut(ai.nuphos.android.data.NuphosApi.Failure.Unauthorized.message) })
        VoiceInput(voiceServices, scope, access) { latestWrite(it) }
    }
    var voiceSendRequested by remember(draft, voice) { mutableStateOf(false) }
    var permissionTarget by remember { mutableStateOf<VoiceInput?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionTarget?.permissionResult(granted)
        permissionTarget = null
    }
    fun recordVoice() {
        try {
            voice.awaitingPermission()
            if (voiceServices.microphonePermissionGranted()) voice.permissionResult(true)
            else if (permissionTarget == null) { permissionTarget = voice; permission.launch(Manifest.permission.RECORD_AUDIO) }
            else voice.cancel()
        } catch (_: Exception) { voice.cancel(); voice.error = resources.getString(R.string.composer_voice_start_failed) }
    }
    fun startVoice() {
        if (voice.active || !effectiveDraftingEnabled || picking) return
        if (!voice.available) { voice.error = resources.getString(R.string.composer_voice_unavailable); return }
        focusManager.clearFocus()
        keyboard?.hide()
        voice.checkAccess(::recordVoice)
    }
    var answeredVoiceRequest by remember { mutableStateOf(0L) }
    LaunchedEffect(voiceRequest, effectiveDraftingEnabled) {
        if (voiceRequest != 0L && voiceRequest != answeredVoiceRequest && effectiveDraftingEnabled) {
            answeredVoiceRequest = voiceRequest
            startVoice()
        }
    }
    val voiceView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(voice.phase == VoiceInput.Phase.Recording, voiceView) {
        val previous = voiceView.keepScreenOn
        if (voice.phase == VoiceInput.Phase.Recording) voiceView.keepScreenOn = true
        onDispose { voiceView.keepScreenOn = previous }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(voice, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { voice.cancel() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); voice.cancel() }
    }
    LaunchedEffect(effectiveDraftingEnabled) { if (!effectiveDraftingEnabled) attachmentJob?.cancel() }
    LaunchedEffect(effectiveDraftingEnabled) { if (!effectiveDraftingEnabled) voice.cancel() }
    BackHandler(enabled = voice.active) { voice.cancel() }
    voice.error?.let { message ->
        NuphosAlertDialog(onDismissRequest = { voice.error = null }, title = { Text(stringResource(R.string.composer_voice_failed)) },
            text = { Column {
                Text(message)
                voice.pendingText?.let { words -> androidx.compose.foundation.text.selection.SelectionContainer { Text(words) } }
            } },
            confirmButton = {
                if (voice.pendingText != null) NuphosDialogButton(onClick = voice::retryText) { Text(stringResource(R.string.composer_add_to_draft)) }
                else NuphosDialogButton(onClick = { voice.error = null }) { Text(stringResource(R.string.composer_ok)) }
            },
            dismissButton = if (voice.pendingText != null) ({ NuphosDialogButton(onClick = voice::discardText) { Text(stringResource(R.string.composer_discard_transcript)) } }) else null)
    }
    val hasText = text.isNotBlank()
    val hasPayload = hasText || attachments.isNotEmpty()
    LaunchedEffect(rejectedSubmission, effectiveDraftingEnabled, savingSend) {
        val rejected = rejectedSubmission ?: return@LaunchedEffect
        if (savingSend || !effectiveDraftingEnabled) return@LaunchedEffect
        // The unsent message goes above anything already typed, as on iOS.
        val merged = listOf(rejected.text, text).filter { it.isNotEmpty() }.joinToString("\n\n")
        updateText(merged)
        // A draft that could not be saved keeps the message where it is.
        if (fieldState.text.toString() != merged) return@LaunchedEffect
        attachments.addAll(0, rejected.attachments)
        onRejectedRestored()
    }

    LaunchedEffect(sharedSubmission, effectiveDraftingEnabled, savingSend) {
        val shared = sharedSubmission ?: return@LaunchedEffect
        if (savingSend || !effectiveDraftingEnabled) return@LaunchedEffect
        val merged = listOf(shared.text, text).filter { it.isNotEmpty() }.joinToString("\n\n")
        updateText(merged)
        // A draft that could not be saved keeps the share where it is.
        if (fieldState.text.toString() != merged) return@LaunchedEffect
        attachments.addAll(0, shared.attachments)
        onSharedTaken()
    }

    LaunchedEffect(recalledFiles, effectiveDraftingEnabled, savingSend, attachments.size) {
        if (effectiveDraftingEnabled && !savingSend && recalledFiles.isNotEmpty()) {
            try {
                val missing = recalledFiles.filter { file -> attachments.none { it.id == file.id } }
                AttachmentTransfers().retain(attachments.toList() + missing)
                attachments.addAll(missing)
                onRecalledFilesRestored()
            } catch (error: Exception) {
                pickerError = resources.getString(R.string.composer_recalled_files_failed)
            }
        }
    }

    // Picker results and suspended reads belong to the exact draft/access scope that started them.
    val selectionScope = remember(draft, effectiveDraftingEnabled, voiceAuth.generation, voiceAuth.user?.id,
        store.workspaceRevision, store.selectedTeam?.id, ai.nuphos.android.session.AiAccess.revision) { Any() }
    val latestSelectionScope by rememberUpdatedState(selectionScope)
    val latestDraftingAllowed by rememberUpdatedState(effectiveDraftingEnabled && !savingSend)
    var pickerTarget by remember { mutableStateOf<Any?>(null) }
    fun loadSelection(uris: List<Uri>, images: Boolean, permissionOwner: Any? = null) {
        if (!effectiveDraftingEnabled || savingSend || voice.active) return
        if (picking) { pickerError = resources.getString(R.string.composer_files_still_loading); return }
        if (uris.isEmpty()) return
        picking = true
        pickerError = null
        val existing = attachments.toList()
        attachmentJob = scope.launch {
            var loaded: List<ComposerAttachment> = emptyList()
            try {
                require(existing.size + uris.size <= AttachmentTransfers.MAX_FILES) { resources.getString(R.string.composer_max_files) }
                withContext(Dispatchers.IO) {
                    val work = currentCoroutineContext()
                    val inputs = uris.map { selectionInput(context, it, images) }
                    loaded = AttachmentRetention(File(context.filesDir, "chat-attachments")).retain(
                        existing, inputs, check = { work.ensureActive() }, prepareImage = ::loadImage,
                    )
                }
                check(latestSelectionScope === selectionScope && latestDraftingAllowed) {
                    resources.getString(R.string.composer_draft_changed_reading)
                }
                AttachmentTransfers().retain(attachments.toList() + loaded)
                attachments.addAll(loaded)
            } catch (e: Exception) {
                loaded.forEach { it.releaseOwnedCopy() }
                if (e is CancellationException) throw e
                pickerError = e.message ?: resources.getString(R.string.composer_read_files_failed)
            } finally {
                java.lang.ref.Reference.reachabilityFence(permissionOwner)
                picking = false
            }
        }
    }
    fun pickerResult(uris: List<Uri>, images: Boolean) {
        val target = pickerTarget
        pickerTarget = null
        if (uris.isEmpty()) return
        if (target !== selectionScope || !effectiveDraftingEnabled || savingSend || voice.active) {
            pickerError = resources.getString(R.string.composer_draft_changed_choosing)
            return
        }
        loadSelection(uris, images)
    }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(PhotoLimit)) { pickerResult(it, true) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { pickerResult(it, false) }

    val receiveContent = ReceiveContentListener { content ->
        if (!effectiveDraftingEnabled || voice.active) content else {
            val uris = mutableListOf<Uri>()
            val remaining = content.consume { item ->
                val uri = item.uri
                if (uri?.scheme == "content") {
                    uris += uri
                    true
                } else false
            }
            if (uris.isNotEmpty()) loadSelection(uris, false, content)
            remaining
        }
    }

    val incomingShare by incomingShares.state.collectAsState()
    LaunchedEffect(incomingShare, draft, effectiveDraftingEnabled, store.selectedTeam?.id, savingSend) {
        val shared = incomingShare ?: return@LaunchedEffect
        val lease = draft ?: return@LaunchedEffect
        if (savingSend || !effectiveDraftingEnabled || store.selectedTeam?.id != lease.key.teamId || shared.destination != lease.key || shared.loading || shared.error != null) return@LaunchedEffect
        var staged = emptyList<ComposerAttachment>()
        val before = attachments.toList()
        try {
            require(before.size + shared.attachments.size <= AttachmentTransfers.MAX_FILES)
            if (before.isNotEmpty() || shared.attachments.isNotEmpty()) AttachmentTransfers().retain(before + shared.attachments)
            withContext(Dispatchers.IO) {
                val work = currentCoroutineContext()
                staged = incomingShares.prepare(before + shared.attachments) { work.ensureActive() }
            }
            withContext(Dispatchers.Main.immediate) {
                if (!effectiveDraftingEnabled || store.selectedTeam?.id != lease.key.teamId || incomingShares.state.value?.id != shared.id ||
                    attachments.map { it.id } != before.map { it.id }) throw CancellationException("Draft changed")
                val merged = listOf(fieldState.text.toString(), shared.text).filter { it.isNotEmpty() }.joinToString("\n\n")
                // Durable transaction consumes the share and publishes text+files together before any preference update.
                val receivingJob = currentCoroutineContext()
                if (!incomingShares.consumed(shared.id, lease.key, merged, staged) {
                        // Publish the IO-committed projection and update this composer before clearing the pending-share flow.
                        if (receivingJob.isActive && effectiveDraftingEnabled && store.selectedTeam?.id == lease.key.teamId &&
                            attachments.map { it.id } == before.map { it.id } && lease.write(merged)) {
                            fieldState.edit { replace(0, length, merged); this.selection = TextRange(merged.length) }
                            slashDismissedAt = -1
                            attachments.clear()
                            attachments.addAll(staged)
                            incomingShares.releaseLater(before.filter { old -> staged.none { it === old } })
                        }
                    }) throw CancellationException("Share changed")
            }
        } catch (failure: Exception) {
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main.immediate) {
                // Queue cleanup after any already-enqueued consumption/deletion, so cancellation cannot unlink an in-flight commit.
                incomingShares.releaseUnowned(staged.filter { file -> before.none { it === file } && shared.attachments.none { it === file } })
                if (failure !is CancellationException)
                    incomingShares.failed(shared.id, resources.getString(R.string.composer_share_save_failed), retryable = true)
            }
            if (failure is CancellationException) throw failure
        }
    }

    val resolvedSelection = selection ?: store.credentialSelection
    val resolvedMode = mode ?: store.permissionMode

    fun send(request: SendRequest? = null) {
        if (!hasPayload || (request == null && !canSubmit) || !effectiveDraftingEnabled || picking || savingSend || incomingShare != null || voice.active) {
            request?.refused()
            return
        }
        val key = draft?.key
        val submittedText = text
        val submittedFiles = attachments.toList()
        savingSend = true
        scope.launch {
            var accepted = false
            try {
                key?.let { incomingShares.checkWritable(it) }
                if (!(if (request == null) latestSendAllowed else latestDraftingEnabled) || latestSendKey != key || incomingShares.state.value != null ||
                    (key != null && (!incomingShares.isBound(key.accountId) || store.selectedTeam?.id != key.teamId)) ||
                    fieldState.text.toString() != submittedText || attachments.map { it.id } != submittedFiles.map { it.id }) return@launch
                val submission = ComposerSubmission(SessionMention.expand(submittedText, mentionLinks).trim(), submittedFiles)
                accepted = request?.send?.invoke(submission) ?: latestOnSend(submission)
                if (accepted) {
                    if (key != null) incomingShares.sent(key, submittedFiles) else incomingShares.handoff(submittedFiles)
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                pickerError = if (accepted) resources.getString(R.string.composer_sent_cleanup_failed)
                    else resources.getString(R.string.composer_drafts_update_failed)
            } finally {
                if (accepted) {
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    if (draft != null) draft.submitted(true, submittedText) else localText = ""
                    mentionLinks.clear()
                    // The sent message took the `/`, even when the draft sync already emptied the field.
                    slashDismissedAt = -1
                    if (fieldState.text.toString() == submittedText) fieldState.edit { replace(0, length, "") }
                    attachments.removeAll { file -> submittedFiles.any { it.id == file.id } }
                } else request?.refused()
                savingSend = false
            }
        }
    }

    LaunchedEffect(voice, voiceSendRequested) {
        if (voiceSendRequested) {
            voiceSendRequested = false
            send() // Read the recomposed transcript and recheck the normal send guards.
        }
    }

    // Once a share has landed and nothing else is in progress; a request is handled once.
    var handledRequest by remember { mutableStateOf<SendRequest?>(null) }
    LaunchedEffect(sendRequest, incomingShare, savingSend, picking, voice.active, effectiveDraftingEnabled) {
        val request = sendRequest ?: return@LaunchedEffect
        if (request === handledRequest || incomingShare != null || savingSend || picking || voice.active || !effectiveDraftingEnabled) return@LaunchedEffect
        handledRequest = request
        // Nothing to hand over: the destination opens with an empty composer.
        if (hasPayload) send(request) else if (!request.send(ComposerSubmission("", emptyList()))) request.refused()
    }

    BackHandler(enabled = activeMention != null) {
        dismissedAt = text.lastIndexOf('@')
    }
    BackHandler(enabled = slashRows.isNotEmpty()) {
        slashDismissedAt = text.lastIndexOf('/')
    }

    val colors = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val imeVisible = WindowInsets.isImeVisible
    // A hidden keyboard must not reopen just because the window regains focus.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (!imeVisible) focusManager.clearFocus(force = true)
    }
    var imeWasVisible by remember { mutableStateOf(false) }
    val emptyEditor = text.isEmpty() && attachments.isEmpty()
    // A focusable popup can hide the IME without ending the editing session.
    // Only a keyboard dismissal observed outside the menus should collapse the field.
    val menuOpen = showSettings || showAttachMenu || restoreImeAfterSheet
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(restoreImeAfterSheet) {
        if (!restoreImeAfterSheet) return@LaunchedEffect
        val windowFocused = snapshotFlow { windowInfo.isWindowFocused }
        // A row that opened nothing over this window leaves the keyboard where it is.
        val covered = withTimeoutOrNull(ComposerImeRestore.SHEET_OPEN_TIMEOUT_MS) { windowFocused.first { !it } } != null
        if (covered) {
            windowFocused.first { it }
            androidx.compose.runtime.withFrameNanos { }
            if (latestDraftingEnabled) {
                runCatching { fieldFocus.requestFocus() }
                keyboard?.show()
            }
        }
        restoreImeAfterSheet = false
    }
    LaunchedEffect(imeVisible, focused, menuOpen, emptyEditor) {
        if (!focused || menuOpen) imeWasVisible = false
        else if (imeVisible) imeWasVisible = true
        else if (imeWasVisible && emptyEditor) focusManager.clearFocus()
    }
    val editorExpanded = !emptyEditor || showSettings || focused
    val fieldStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)

    var promptScopeActive by remember(selectionScope) { mutableStateOf(false) }
    DisposableEffect(selectionScope) {
        promptScopeActive = true
        onDispose { promptScopeActive = false }
    }
    val promptOwnerGeneration = voiceAuth.generation
    val promptWorkspaceRevision = store.workspaceRevision
    fun ownsPromptDraft() = promptScopeActive && latestSelectionScope === selectionScope &&
        voiceAuth.generation == promptOwnerGeneration && voiceAuth.token == voiceToken &&
        voiceAuth.user?.id == voiceAccount && voiceAccount != null && voiceTeam != null &&
        store.workspaceRevision == promptWorkspaceRevision && store.selectedTeam?.id == voiceTeam &&
        ai.nuphos.android.session.AiAccess.revision == voiceConsentRevision &&
        ai.nuphos.android.session.AiAccess.allows(voiceToken) &&
        (draft == null || draft.key.accountId == voiceAccount)
    fun canFillPrompt() = effectiveDraftingEnabled && latestSendAllowed && !isStreaming &&
        fieldState.text.isEmpty() && attachments.isEmpty() && recalledFiles.isEmpty() &&
        !savingSend && !picking && !voice.active && voice.pendingText == null && voice.error == null &&
        rejectedSubmission == null && storageError == null && pickerError == null && ownsPromptDraft()
    val suggestion = promptSuggestion()?.takeIf {
        it.isNotBlank() && it.length <= ai.nuphos.android.data.IncomingShareIntents.MAX_TEXT && canFillPrompt()
    }
    val suggestedNextLabel = stringResource(R.string.composer_suggested_next)
    // Stop keeps its own button beside the draft action.
    val sendAction = ComposerAction.current(isStreaming = turnAhead, hasPayload = hasPayload,
        canSteer = canSteer && canSubmit, sendsDuringTurn = sendsDuringTurn, canStop = false)
    val fieldLabel = if (prompt == ComposerPrompt.Ask) placeholder ?: stringResource(prompt.label) else stringResource(prompt.label)
    val hintText = if (prompt == ComposerPrompt.Ask) placeholder ?: stringResource(prompt.hint) else stringResource(prompt.hint)
    val muted = LocalMuted.current
    val showExpandedChrome = editorExpanded && !voice.active
    val attachEnabled = effectiveDraftingEnabled && !savingSend && !picking && !voice.active
    val openPhotos: () -> Unit = {
        pickerTarget = selectionScope
        photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }
    val openFiles: () -> Unit = {
        pickerTarget = selectionScope
        files.launch("*/*")
    }
    val pasteClipboard: () -> Unit = {
        try {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = clipboard.primaryClip
            val uris = mutableListOf<Uri>()
            val pasted = StringBuilder()
            if (clip != null) for (index in 0 until clip.itemCount) {
                val item = clip.getItemAt(index)
                val uri = item.uri
                if (uri != null) {
                    require(uri.scheme == "content") { "Choose this file from Files instead." }
                    uris += uri
                } else item.text?.let { pasted.append(it) }
            }
            if (pasted.isNotEmpty()) updateText(text + pasted)
            if (uris.isNotEmpty()) loadSelection(uris, false, clip)
        } catch (_: Exception) { pickerError = resources.getString(R.string.composer_paste_failed) }
    }
    val chrome = updateTransition(showExpandedChrome, label = "composer")
    val expansion = chrome.animateFloat(
        transitionSpec = { NuphosMotion.settle(NuphosMotion.RESIZE) },
        label = "composer-expansion",
    ) { if (it) 1f else 0f }
    Column(modifier.fillMaxWidth().imePadding().composerBottomPadding(bottomPadding)
        .padding(horizontal = 12.dp).padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (taskComposer) 6.dp else 8.dp)) {
    if (suggestion != null) {
        Surface(
            onClick = {
                if (canFillPrompt() && promptSuggestion() == suggestion) {
                    try { updateText(suggestion) }
                    catch (_: Exception) { pickerError = resources.getString(R.string.composer_draft_save_failed) }
                }
            },
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .testTag("composer-suggestion-chip")
                .semantics { contentDescription = suggestedNextLabel },
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painterResource(R.drawable.composer_lucide_sparkles),
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = colors.secondary,
                )
                Text(
                    suggestion,
                    style = IosText.footnote,
                    color = colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    val settingsControl: @Composable () -> Unit = {
        if (showControls && (chrome.currentState || chrome.targetState)) {
            val hasRuntime = onChooseAgent != null || agentLabel != null
            val hasModel = modelSettings != null && modelSettings.config?.status != "unsupported"
            if (hasRuntime || hasModel || !followsBot) {
                val runtimeTitle = agentRuntimeLabel(agent, agentLabel)
                val modelTitle = modelSettings?.config?.modelTitle ?: stringResource(R.string.composer_model)
                // iOS `ComposerControls.summary`: the runtime, and the model once there is one.
                val summary = when {
                    hasRuntime && hasModel -> "$runtimeTitle · $modelTitle"
                    hasRuntime -> runtimeTitle
                    hasModel -> modelTitle
                    else -> stringResource(R.string.composer_settings)
                }
                // The popover closes cleanly on handoff so its popup window never ghosts over the child sheet.
                fun open(action: () -> Unit) {
                    restoreImeAfterSheet = ComposerImeRestore.shouldRestore(focused, imeVisible)
                    settingsHandoff = true
                    showSettings = false
                    action()
                }
                Box(Modifier.testTag("composer-controls-row")) {
                    ComposerSettingsChip(
                        selection = agent,
                        summary = summary,
                        label = if (hasModel) modelTitle else summary,
                        onClick = {
                            if (showSettings) {
                                settingsHandoff = false
                                showSettings = false
                            } else if (android.os.SystemClock.uptimeMillis() - settingsDismissedAt > ComposerImeRestore.REOPEN_GUARD_MS) {
                                settingsHandoff = false
                                showSettings = true
                            }
                        },
                        provider = agentProvider,
                    )
                    // Never focusable: opening it, its pickers or switching between them keeps the field's keyboard.
                    NuphosPopover(
                        expanded = showSettings,
                        onDismissRequest = {
                            if (showSettings) {
                                settingsHandoff = false
                                showSettings = false
                                settingsDismissedAt = android.os.SystemClock.uptimeMillis()
                            }
                        },
                        focusable = false,
                        instantExit = settingsHandoff,
                    ) {
                        if (hasRuntime) {
                            NuphosPopoverRow(
                                title = stringResource(R.string.agent_runtime),
                                icon = R.drawable.bot_runtime_cpu,
                                value = runtimeTitle,
                                onClick = { open(onChooseAgent ?: { showAgentUsage = true }) },
                                enabled = agentEnabled,
                                contentDescription = agentDescription,
                                modifier = Modifier.testTag("composer-setting-runtime"),
                            )
                        }
                        if (hasModel) {
                            NuphosPopoverRow(
                                title = stringResource(R.string.composer_model),
                                icon = R.drawable.composer_lucide_sparkles,
                                value = modelTitle,
                                onClick = { open { showModel = true } },
                                modifier = Modifier.testTag("composer-setting-model"),
                                // An in-place change that failed or waits shows here; the sheet retries or cancels it.
                                detail = pendingModelSettingsNotice(modelSettings) ?: modelSettings.error,
                                detailColor = if (modelSettings.error != null) MaterialTheme.colorScheme.error else Color.Unspecified,
                            )
                            // Effort and fast: the choices the runtime reports, set in place.
                            modelSettings.config?.options.orEmpty().filter { it.kind != "model" }.forEach { option ->
                                NuphosPopoverPickerRow(
                                    title = option.name,
                                    icon = R.drawable.bot_access_sliders,
                                    choices = option.visibleChoices.map { it.value to it.name },
                                    selected = modelSettings.pending[option.id] ?: option.currentValue,
                                    onSelect = { value -> scope.launch { modelSettings.select(option.id, value) } },
                                    enabled = modelSettings.canEdit,
                                    modifier = Modifier.testTag("composer-setting-${option.kind}"),
                                    focusable = false,
                                )
                            }
                        }
                        if (!followsBot) {
                            if (hasRuntime || hasModel) NuphosMenuDivider()
                            val credentialCount = resolvedSelection.count(devices = false)
                            val computerCount = resolvedSelection.count(devices = true)
                            NuphosPopoverPickerRow(
                                title = stringResource(R.string.composer_permissions),
                                icon = R.drawable.chat_lucide_shield,
                                choices = PermissionMode.entries.map { it.raw to it.title },
                                selected = resolvedMode.raw,
                                onSelect = { raw ->
                                    val picked = PermissionMode.entries.first { it.raw == raw }
                                    onModeChange?.invoke(picked) ?: store.updatePermissionMode(picked)
                                },
                                modifier = Modifier.testTag("composer-setting-permissions"),
                                focusable = false,
                            )
                            NuphosPopoverRow(
                                title = stringResource(R.string.composer_credentials),
                                icon = R.drawable.composer_lucide_key_round,
                                value = if (resolvedSelection.allCredentials) stringResource(R.string.composer_all_credentials)
                                    else if (credentialCount == 0) stringResource(R.string.composer_none)
                                    else credentialCount.toString(),
                                onClick = { open { showIam = true } },
                                modifier = Modifier.testTag("composer-setting-credentials"),
                            )
                            NuphosPopoverRow(
                                title = stringResource(R.string.composer_computers),
                                icon = R.drawable.bot_access_laptop,
                                value = if (resolvedSelection.allDevices) stringResource(R.string.composer_all_computers)
                                    else if (computerCount == 0) stringResource(R.string.composer_none)
                                    else computerCount.toString(),
                                onClick = { open { showComputers = true } },
                                modifier = Modifier.testTag("composer-setting-computers"),
                            )
                        }
                    }
                }
            }
        }
    }

    // The surface takes the actual intermediate height. Clipping a pre-expanded surface
    // would cut through its top corners and hide the cursor on the first few frames.
    val composerShape = RoundedCornerShape(32.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("chat-composer-surface")
            .pullDownToDismiss(enabled = focused, keepsDragsOnField = hasText) { focusManager.clearFocus(); keyboard?.hide() },
        shape = composerShape,
        // The shared chrome fill: the same grey as Home's navigation bar and every top-bar button.
        color = ai.nuphos.android.ui.components.NuphosChromeDefaults.containerColor(),
        border = null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val top = lerp(0, 6.dp.roundToPx(), expansion.value)
                    val body = measurable.measure(constraints.offset(vertical = -top))
                    layout(body.width, body.height + top) { body.placeRelative(0, top) }
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // As on iOS (ChatComposerBar.swift:107-110, 341-375): below controls, matching computers then Bots and Tasks.
            val showMentions = !taskComposer || !voice.active
            val mentionComputers = if (showMentions && activeMention != null && devices != null && mentions != null && devices.teamId == mentions.teamId)
                DeviceMention.results(deviceRows, activeMention, resolvedSelection).take(3) else emptyList()
            if (showMentions && activeMention != null && mentions != null && (mentionComputers.isNotEmpty() || mentionRows.isNotEmpty())) {
                Column(Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()).testTag("composer-mentions")) {
                    mentionComputers.forEach { device ->
                        // Two computers with one name keep the short id that tells them apart; an offline one stays
                        // listed but cannot be picked, as before.
                        MentionRow(device.label, enabled = !device.unavailable, detail = DeviceMention.identity(device, deviceRows), onClick = {
                            if (SessionMention.query(fieldValue) == activeMention && effectiveDraftingEnabled) {
                                // Do not insert text on rejected selection; never interpret typed @text as IAM.
                                if (devices!!.pick(device)) updateText(SessionMention.insert(text, "@" + device.label))
                                else devicePickFailed = true
                            }
                        }) {
                            val icon = if (taskComposer) painterResource(R.drawable.bot_access_laptop) else rememberVectorPainter(Icons.Outlined.Computer)
                            Icon(icon, null, Modifier.size(13.dp), tint = if (taskComposer) muted else colors.onSurfaceVariant)
                        }
                    }
                    mentionRows.forEach { row ->
                        MentionRow(row.displayTitle, detail = row.agentRuntime?.let(ai.nuphos.android.model.RuntimeIdentity::name), onClick = {
                            // Recheck the current draft; never insert a result from a replaced query.
                            if (SessionMention.query(fieldValue) == activeMention && effectiveDraftingEnabled) {
                                val name = "@" + row.displayTitle
                                val link = SessionMention.pickedLink(mentions, row.sessionId)
                                if (link == null) mentionLinks.remove(name) else mentionLinks[name] = link
                                updateText(SessionMention.insert(text, name))
                            }
                        }) { AgentAvatar(row.sessionId, row.agentRuntime, 20.dp) }
                    }
                }
            }
            if (slashRows.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()).testTag("composer-slash")) {
                    slashRows.forEach { command ->
                        SlashRow(command) {
                            // Recheck the current draft; never write a command over a replaced query.
                            if (SlashCommands.query(fieldValue) == activeSlash && effectiveDraftingEnabled) updateText(SlashCommands.insert(text, command))
                        }
                    }
                }
            }
            if (devicePickFailed) Text(stringResource(R.string.composer_computer_pick_failed), style = IosText.footnote,
                color = colors.error, modifier = Modifier.padding(horizontal = 16.dp))
            if (picking) Text(stringResource(R.string.composer_reading_files), modifier = Modifier.padding(horizontal = 12.dp))
            (pickerError ?: storageError)?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 12.dp)) }

            AnimatedVisibility(
                visible = attachments.isNotEmpty() && !voice.active,
                enter = fadeIn(motionScheme.fastEffectsSpec()) + expandVertically(motionScheme.fastSpatialSpec()),
                exit = fadeOut(motionScheme.fastEffectsSpec()) + shrinkVertically(motionScheme.fastSpatialSpec()),
            ) {
                LazyRow(
                    Modifier.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(attachments, key = { it.id }) { attachment ->
                        AttachmentTile(attachment, taskComposer) {
                            if (!savingSend) scope.launch {
                                try {
                                    draft?.key?.let { incomingShares.forgetAttachment(it, attachment.id) }
                                    attachments.removeAll { it.id == attachment.id }
                                    withContext(Dispatchers.IO) { attachment.releaseOwnedCopy() }
                                } catch (failure: Exception) {
                                    if (failure is CancellationException) throw failure
                                    pickerError = resources.getString(R.string.composer_remove_attachment_failed)
                                }
                            }
                        }
                    }
                }
            }

            if (voice.active) {
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    VoiceRecordingBar(voice, taskComposer = taskComposer, canSend = canSubmit && effectiveDraftingEnabled && !savingSend && !picking, onSendReady = { voiceSendRequested = true })
                }
            } else ComposerLayout(expansion = expansion, settings = settingsControl, attach = {
                Box {
                    val attachLabel = stringResource(R.string.composer_attachments)
                    IconButton(
                        onClick = {
                            if (showAttachMenu) {
                                showAttachMenu = false
                            } else if (android.os.SystemClock.uptimeMillis() - attachMenuDismissedAt > 200L) {
                                showAttachMenu = true
                            }
                        },
                        enabled = attachEnabled,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(44.dp).testTag("composer-attach")
                            .semantics { contentDescription = attachLabel },
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                        ),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                    val photosLabel = stringResource(R.string.composer_photos)
                    val filesLabel = stringResource(R.string.composer_files)
                    val pasteLabel = stringResource(R.string.composer_paste)
                    NuphosMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = {
                            if (showAttachMenu) {
                                showAttachMenu = false
                                attachMenuDismissedAt = android.os.SystemClock.uptimeMillis()
                            }
                        },
                        focusable = false,
                    ) {
                        NuphosMenuItem(
                            text = photosLabel,
                            leadingIcon = { tint -> Icon(if (taskComposer) painterResource(R.drawable.composer_lucide_image) else rememberVectorPainter(Icons.Outlined.Photo), null, Modifier.size(18.dp), tint = tint) },
                            enabled = attachEnabled,
                            modifier = Modifier.testTag("composer-attach-photos").semantics { contentDescription = photosLabel },
                            onClick = { showAttachMenu = false; openPhotos() },
                        )
                        NuphosMenuItem(
                            text = filesLabel,
                            leadingIcon = { tint -> Icon(if (taskComposer) painterResource(R.drawable.bot_paperclip) else rememberVectorPainter(Icons.Outlined.AttachFile), null, Modifier.size(18.dp), tint = tint) },
                            enabled = attachEnabled,
                            modifier = Modifier.testTag("composer-attach-files").semantics { contentDescription = filesLabel },
                            onClick = { showAttachMenu = false; openFiles() },
                        )
                        NuphosMenuItem(
                            text = pasteLabel,
                            leadingIcon = { tint -> Icon(if (taskComposer) painterResource(R.drawable.composer_lucide_clipboard_list) else rememberVectorPainter(Icons.Outlined.ContentPaste), null, Modifier.size(18.dp), tint = tint) },
                            enabled = attachEnabled,
                            modifier = Modifier.testTag("composer-attach-paste").semantics { contentDescription = pasteLabel },
                            onClick = { showAttachMenu = false; pasteClipboard() },
                        )
                    }
                }
            }, actions = {
                Row(
                    Modifier.testTag("composer-bottom-bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VoiceMic(taskComposer = taskComposer, enabled = effectiveDraftingEnabled && !picking, onClick = ::startVoice)
                    val stoppable = onStop != null && (isStreaming || stopsRuntimeTurn)
                    if (stoppable) {
                        ComposerPrimaryAction(action = ComposerAction.Stop, enabled = true, onClick = checkNotNull(onStop))
                    }
                    // Test the draft itself, even while a waking Bot cannot accept it (#8016).
                    if (!stoppable && !hasPayload && text.isEmpty() && onStartCall != null) {
                        ComposerPrimaryAction(
                            action = ComposerAction.Call,
                            enabled = callDisabledReason == null && canSubmit && attachEnabled,
                            disabledReason = callDisabledReason,
                            onClick = onStartCall,
                        )
                    } else if (!stoppable || hasPayload) {
                        ComposerPrimaryAction(
                            action = sendAction,
                            enabled = hasPayload && canSubmit && effectiveDraftingEnabled && !picking && !savingSend,
                            onClick = { send() },
                        )
                    }
                }
            }) {
                BasicTextField(
                    state = fieldState,
                    inputTransformation = InputTransformation {
                        if (!effectiveDraftingEnabled || savingSend) revertAllChanges()
                        else {
                            val value = asCharSequence().toString()
                            if (SessionMention.query(value) == null) dismissedAt = -1
                            if (SlashCommands.query(value) == null) slashDismissedAt = -1
                            try {
                                draft?.key?.let { incomingShares.writeText(it, value) }
                                if (draft != null) draft.write(value) else localText = value
                            } catch (_: Exception) {
                                revertAllChanges()
                                pickerError = resources.getString(R.string.composer_draft_save_failed)
                            }
                        }
                    },
                    enabled = effectiveDraftingEnabled && !savingSend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(NuphosMotion.settle(NuphosMotion.CONTENT))
                        .contentReceiver(receiveContent)
                        .heightIn(min = 44.dp, max = 200.dp)
                        .padding(vertical = 6.dp)
                        .focusRequester(fieldFocus)
                        .onPreInterceptKeyBeforeSoftKeyboard { event ->
                            if (event.key == Key.Back && (showAttachMenu || showSettings)) {
                                if (event.type == KeyEventType.KeyUp) { showAttachMenu = false; showSettings = false }
                                true
                            } else {
                                false
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            val hardware = event.nativeKeyEvent.device?.isVirtual == false
                            if (!composerReturnSends(event.key, event.isShiftPressed, hardware, fieldState.composition != null)) false
                            else {
                                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) send()
                                true
                            }
                        }
                        .onFocusChanged { state ->
                            focused = state.isFocused
                        }
                        .semantics {
                            contentDescription = fieldLabel
                        },
                    textStyle = fieldStyle,
                    outputTransformation = OutputTransformation {
                        SlashCommands.leading(asCharSequence().toString(), slashCommands)?.let { range ->
                            addStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = colors.primary, background = colors.primary.copy(alpha = 0.12f)),
                                range.first, range.last + 1)
                        }
                    },
                    cursorBrush = SolidColor(colors.primary),
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = if (editorExpanded) 8 else 1),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
                    onKeyboardAction = KeyboardActionHandler { send() },
                    decorator = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) {
                                Crossfade(
                                    targetState = hintText,
                                    animationSpec = motionScheme.fastEffectsSpec(),
                                    label = "composer-hint",
                                ) { currentHint ->
                                    Text(
                                        currentHint,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = muted,
                                    )
                                }
                            }
                            inner()
                        }
                    },
                )
            }
        }
    }
    if (showAgentUsage) {
        NuphosAlertDialog(onDismissRequest = { showAgentUsage = false },
            title = { Text(agentLabel ?: stringResource(R.string.composer_runtime_usage)) },
            text = { ai.nuphos.android.ui.agent.RuntimeUsage(agentQuota) },
            confirmButton = { NuphosDialogButton(onClick = { showAgentUsage = false }) { Text(stringResource(R.string.done)) } })
    }
    if (showModel && modelSettings != null) ModelSettingsSheet(modelSettings, onDismiss = { showModel = false })
    if (showComputers) {
        var pending by remember(draft, store.workspaceRevision, resolvedSelection) { mutableStateOf(resolvedSelection) }
        CredentialPickerSheet(
            selection = pending,
            onSelectionChange = { pending = it },
            onDismiss = { showComputers = false },
            computersOnly = true,
            onConfirm = {
                if (effectiveDraftingEnabled && showControls) {
                    onSelectionChange?.invoke(pending) ?: store.updateCredentialSelection(pending)
                }
                showComputers = false
            },
        )
    }
    if (showIam) {
        CredentialPickerSheet(
            selection = resolvedSelection,
            onSelectionChange = {
                onSelectionChange?.invoke(it) ?: store.updateCredentialSelection(it)
            },
            onDismiss = { showIam = false },
        )
    }
    }
}

/**
 * Whether a key sends the draft: Return or keypad Enter from a hardware keyboard, without Shift and
 * outside an IME composition (iOS ComposerReturn.swift:13-15). Shift-Return and the on-screen
 * keyboard's Return still break the line.
 */
internal fun composerReturnSends(key: Key, shift: Boolean, hardware: Boolean, composing: Boolean): Boolean =
    (key == Key.Enter || key == Key.NumPadEnter) && hardware && !shift && !composing

/** iOS `mentionRow` (ChatComposerBar.swift:363-378): the icon, then the title in `.subheadline`, 16 by 8 in. */
@Composable
private fun MentionRow(title: String, onClick: () -> Unit, enabled: Boolean = true, detail: String? = null, icon: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(title, Modifier.weight(1f, fill = false), style = IosText.subheadline, color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        detail?.let { Text(it, style = IosText.footnote, color = colors.onSurfaceVariant, maxLines = 1) }
    }
}

/** A `/` menu row, 48dp at least: the command in monospace with its hint, and what it does on one line under it. */
@Composable
private fun SlashRow(command: AgentCommand, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp).testTag("composer-slash-row"),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("/" + command.name, Modifier.weight(1f, fill = false), style = IosText.subheadline, fontFamily = FontFamily.Monospace,
                color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            command.hint?.let { Text(it, style = IosText.footnote, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (command.description.isNotBlank()) Text(command.description, style = IosText.footnote, color = colors.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Compact model label in the expanded composer toolbar. */
@Composable
internal fun ComposerChip(
    title: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    showsChevron: Boolean = true,
    modifier: Modifier = Modifier,
    labelModifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val fill = colors.surfaceContainerLowest
    val contentAlpha = if (enabled) 1f else 0.38f
    val fg = colors.onSurface.copy(alpha = contentAlpha)
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides fg,
    ) {
        Row(
            modifier = modifier
                .clip(CircleShape)
                .background(fill, CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 34.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingIcon?.invoke()
            Text(
                text = title,
                style = IosText.caption.copy(fontWeight = FontWeight.Medium),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = labelModifier.weight(1f, fill = false),
            )
            if (showsChevron) {
                Icon(
                    painterResource(R.drawable.home_toolbar_chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(9.dp),
                    tint = LocalMuted.current.copy(alpha = contentAlpha),
                )
            }
        }
    }
}

/** Follow the keyboard's inset animation directly. A floating IME has no docked height. */
@Composable
private fun Modifier.composerBottomPadding(closed: Dp): Modifier {
    val ime = WindowInsets.ime
    val navigation = WindowInsets.navigationBars
    return layout { measurable, constraints ->
        val rise = (ime.getBottom(this) - navigation.getBottom(this)).coerceAtLeast(0)
        val fraction = (rise / 120.dp.toPx()).coerceAtMost(1f)
        val bottom = lerp(closed.roundToPx(), ComposerDockMetrics.BOTTOM_IME_OPEN_DP.dp.roundToPx(), fraction)
        val child = measurable.measure(constraints.offset(vertical = -bottom))
        layout(child.width, child.height + bottom) { child.placeRelative(0, 0) }
    }
}

/** Measure controls first so a narrow screen or a second send action can only shorten the chip.
 * The editor stays in one composition slot across both arrangements, preserving IME and selection. */
@Composable
private fun ComposerLayout(
    expansion: State<Float>,
    settings: @Composable () -> Unit,
    attach: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    editor: @Composable () -> Unit,
) {
    androidx.compose.ui.layout.Layout(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        content = {
            Box { attach() }
            Box { actions() }
            Box { settings() }
            Box { editor() }
        },
    ) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val width = constraints.maxWidth
        val start = children[0].measure(loose)
        val end = children[1].measure(loose)
        val gap = 4.dp.roundToPx()
        val middle = (width - start.width - end.width - gap * 2).coerceAtLeast(0)
        val chip = children[2].measure(loose.copy(maxWidth = middle))
        val barHeight = maxOf(start.height, end.height, chip.height)
        // Read the shared progress during measurement, without recomposing the text field.
        // Clear the plus button vertically before moving the editor across it.
        val progress = expansion.value.coerceIn(0f, 1f)
        val horizontal = ((progress - 0.32f) / 0.68f).coerceIn(0f, 1f)
        val expandedInset = 12.dp.roundToPx()
        val inset = lerp(start.width + gap, expandedInset, horizontal)
        val field = children[3].measure(loose.copy(
            maxWidth = lerp(middle, (width - expandedInset * 2).coerceAtLeast(0), horizontal),
            maxHeight = (loose.maxHeight - lerp(0, barHeight, progress)).coerceAtLeast(0),
        ))
        val single = maxOf(field.height, barHeight)
        val height = lerp(single, field.height + barHeight, progress)
        layout(width, height) {
            val barCenter = height - barHeight / 2
            start.placeRelative(0, barCenter - start.height / 2)
            end.placeRelative(width - end.width, barCenter - end.height / 2)
            field.placeRelative(inset, lerp((single - field.height) / 2, 0, progress))
            // Keep the model control out of the editor's path in both directions.
            if (progress > 0.6f && chip.width > 0) {
                chip.placeRelativeWithLayer(start.width + gap, barCenter - chip.height / 2) {
                    alpha = ((progress - 0.6f) / 0.4f).coerceIn(0f, 1f)
                }
            }
        }
    }
}

/**
 * A downward drag that starts on the composer puts the keyboard away, as iOS does with a 12pt
 * vertical drag (ChatComposerBar.swift:240-249). While there is text, drags that start on the field
 * stay with it so it can still scroll and select; this watches without consuming them.
 */
private fun Modifier.pullDownToDismiss(enabled: Boolean, keepsDragsOnField: Boolean, onDismiss: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(keepsDragsOnField) {
        val threshold = 12.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var dx = 0f
            var dy = 0f
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                // A drag the field took for its own scrolling or selection is not a dismissal.
                if (keepsDragsOnField && change.isConsumed) break
                // Read past a consumption the field made while the draft is empty and its drags are not kept.
                val delta = change.positionChangeIgnoreConsumed()
                dx += delta.x
                dy += delta.y
                if (dy > threshold && dy > abs(dx)) {
                    onDismiss()
                    break
                }
            }
        }
    }

/**
 * One M3E Expressive primary action (`FilledIconButton` with shape-morph press): Stop while
 * streaming, Send for drafts, Call in eligible empty chats, a quiet tonal disc otherwise.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ComposerPrimaryAction(action: ComposerAction, enabled: Boolean, disabledReason: String? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val stop = action == ComposerAction.Stop
    val call = action == ComposerAction.Call
    val container by animateColorAsState(
        targetValue = when { stop -> colors.errorContainer; enabled -> colors.primary; else -> colors.surfaceContainerHighest },
        animationSpec = motion.fastEffectsSpec(), label = "composer-send-bg",
    )
    val content by animateColorAsState(
        targetValue = when { stop -> colors.onErrorContainer; enabled -> colors.onPrimary; else -> colors.onSurfaceVariant },
        animationSpec = motion.fastEffectsSpec(), label = "composer-send-fg",
    )
    val sendLabel = stringResource(action.label)
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier
            .size(44.dp)
            .testTag(when { stop -> "composer-stop"; call -> "live-voice-call"; else -> "composer-send" })
            .semantics {
                role = Role.Button
                contentDescription = sendLabel
                disabledReason?.let { stateDescription = it }
            },
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container,
            disabledContentColor = content,
        ),
    ) {
        Crossfade(targetState = action.icon, animationSpec = motion.fastEffectsSpec(), label = "composer-send-icon") { iconRes ->
            Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Mirrors iOS `ComposerAttachment`: a 64dp thumbnail with an 18dp remove disc
 * nudged past its top-end corner. The disc is a plain clickable rather than an
 * [IconButton], whose 48dp minimum touch target drew a ripple over a quarter of
 * the thumbnail; the invisible hit area is widened to 34dp instead. The tile
 * pads by the hit box's full overhang, because touches outside a parent's
 * bounds are not delivered and would otherwise shave 8dp off two sides.
 */
/** The most photos and videos picked at once, as iOS (ChatComposerBar.swift:208). */
internal const val PhotoLimit = 6

@Composable
private fun AttachmentTile(attachment: ComposerAttachment, taskComposer: Boolean, onRemove: () -> Unit) {
    Box(Modifier.padding(top = RemoveBadgeHitOverhang, end = RemoveBadgeHitOverhang)) {
        AttachmentThumbnail(attachment, taskComposer = taskComposer)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = RemoveBadgeHitOverhang, y = -RemoveBadgeHitOverhang)
                .size(RemoveBadgeHitSize)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = onRemove,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(RemoveBadgeSize).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.dock_lucide_x), contentDescription = stringResource(R.string.composer_remove), tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(9.dp))
            }
        }
    }
}

private val RemoveBadgeSize = 18.dp
private val RemoveBadgeHitSize = 34.dp
/** How far the badge pokes out past the thumbnail corner. */
private val RemoveBadgeOverhang = 5.dp
/** Offset of the hit box so its centered badge lands at [RemoveBadgeOverhang]. */
private val RemoveBadgeHitOverhang = (RemoveBadgeHitSize - RemoveBadgeSize) / 2 + RemoveBadgeOverhang

/**
 * iOS `AttachmentPreview`: a photo's or video's [size] square, or a file's extension on a plain card, 12 corners.
 * [ring] adds the composer's hairline (ComposerAttachment.swift:135); a sending message's thumbnails have none.
 */
@Composable
internal fun AttachmentThumbnail(attachment: ComposerAttachment, size: Dp = 64.dp, ring: Boolean = true, taskComposer: Boolean = false) {
    Box(Modifier.size(size).then(if (ring) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(12.dp)) else Modifier)) {
        val retainedImage = (attachment.kind as? ComposerAttachment.Kind.RetainedFile)?.takeIf { it.image }
        // A video shows as its posted tile will, as on iOS: its first frame under a play glyph.
        // The frame is read off the main thread; until then, or if it can't be read, the tile stays black.
        val video = (attachment.kind as? ComposerAttachment.Kind.RetainedFile)?.takeIf { it.mime.startsWith("video/") }
        val frame by produceState<ImageBitmap?>(null, video) {
            value = video?.let { withContext(Dispatchers.IO) { VideoFrames.first(it.source.file, { error("Local video only") }, 256) } }
        }
        if (video != null) {
            Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(Color.Black).testTag("composer-video"), contentAlignment = Alignment.Center) {
                frame?.let { Image(it, contentDescription = attachment.name, modifier = Modifier.size(size).testTag("composer-video-frame"), contentScale = ContentScale.Crop) }
                Box(Modifier.size(28.dp).background(Color.Black.copy(alpha = .6f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp), tint = Color.White)
                }
            }
        } else if (retainedImage != null) {
            coil3.compose.AsyncImage(model = retainedImage.source.file, contentDescription = attachment.name,
                modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
        } else when (val kind = attachment.kind) {
            is ComposerAttachment.Kind.Image -> {
                val bmp = remember(kind) { BitmapFactory.decodeByteArray(kind.jpeg, 0, kind.jpeg.size)?.asImageBitmap() }
                if (bmp != null) {
                    Image(bmp, contentDescription = attachment.name, modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                }
            }
            is ComposerAttachment.Kind.File, is ComposerAttachment.Kind.RetainedFile -> {
                if (!taskComposer) {
                    Column(
                        Modifier.size(size).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.InsertDriveFile, contentDescription = null)
                        Text(attachment.fileExtension, style = MaterialTheme.typography.labelSmall)
                    }
                } else Column(
                    Modifier
                        .size(size)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        painterResource(R.drawable.composer_lucide_file),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        attachment.fileExtension.ifBlank { "FILE" },
                        style = TextStyle(fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = LocalMuted.current,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

internal fun selectionInput(context: android.content.Context, uri: Uri, images: Boolean): AttachmentRetention.Input {
    require(uri.scheme == "content") { context.getString(R.string.composer_content_only) }
    var name = "attachment"
    var size: Long? = null
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameColumn >= 0 && !cursor.isNull(nameColumn)) name = cursor.getString(nameColumn)?.takeIf { it.isNotBlank() } ?: name
            if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn).takeIf { it >= 0 }
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return AttachmentRetention.Input(name, mime, size, (images && !mime.startsWith("video/")) || mime.startsWith("image/")) {
        requireNotNull(context.contentResolver.openInputStream(uri)) { context.getString(R.string.composer_open_file_failed) }
    }
}

private fun imageInput(input: AttachmentRetention.Input): InputStream = object : FilterInputStream(input.open()) {
    private var readBytes = 0L
    private fun count(size: Int): Int {
        if (size > 0) {
            readBytes += size
            require(readBytes <= AttachmentTransfers.MAX_FILE_BYTES) { "Image exceeds 100 MiB." }
        }
        return size
    }
    override fun read(): Int = super.read().also { if (it >= 0) count(1) }
    override fun read(bytes: ByteArray, offset: Int, length: Int): Int = count(`in`.read(bytes, offset, minOf(length.toLong(), AttachmentTransfers.MAX_FILE_BYTES - readBytes + 1).toInt()))
    override fun skip(count: Long): Long {
        val skipped = `in`.skip(minOf(count, AttachmentTransfers.MAX_FILE_BYTES - readBytes + 1))
        readBytes += skipped
        require(readBytes <= AttachmentTransfers.MAX_FILE_BYTES) { "Image exceeds 100 MiB." }
        return skipped
    }
}

internal fun loadImage(input: AttachmentRetention.Input, remaining: Long): ComposerAttachment {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    imageInput(input).use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "This image cannot be read." }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3136) sample *= 2
    val bitmap = requireNotNull(imageInput(input).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }) { "This image cannot be read." }
    val scale = minOf(1f, 1568f / maxOf(bitmap.width, bitmap.height))
    var resized = bitmap
    val out = object : ByteArrayOutputStream() {
        override fun write(value: Int) {
            require(size().toLong() + 1 <= remaining) { "Image exceeds the remaining attachment size limit." }
            super.write(value)
        }
        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            require(size().toLong() + length <= remaining) { "Image exceeds the remaining attachment size limit." }
            super.write(bytes, offset, length)
        }
    }
    try {
        if (scale < 1f) resized = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
        check(resized.compress(Bitmap.CompressFormat.JPEG, 80, out)) { "Could not prepare the image." }
    } finally { if (resized !== bitmap) resized.recycle(); bitmap.recycle() }
    val name = input.name.substringBeforeLast('.', input.name) + ".jpg"
    return ComposerAttachment(name = name, kind = ComposerAttachment.Kind.Image(out.toByteArray()))
}

/** How the composer keeps the keyboard across its settings popover and the sheets its rows open. */
internal object ComposerImeRestore {
    /** A tap that dismissed a non-focusable menu through its own chip does not reopen it within this window. */
    const val REOPEN_GUARD_MS = 200L
    /** How long a row's sheet may take to cover the composer's window before the restore is dropped. */
    const val SHEET_OPEN_TIMEOUT_MS = 1_500L

    /** The keyboard comes back after a row's sheet only if the field had it when the row was tapped. */
    fun shouldRestore(focused: Boolean, imeVisible: Boolean): Boolean = focused && imeVisible
}
