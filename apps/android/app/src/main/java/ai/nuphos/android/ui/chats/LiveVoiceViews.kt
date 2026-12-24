package ai.nuphos.android.ui.chats

import ai.nuphos.android.R
import ai.nuphos.android.livevoice.LiveVoiceEnd
import ai.nuphos.android.livevoice.LiveVoicePhase
import ai.nuphos.android.model.ChatFace
import ai.nuphos.android.ui.chat.ComposerDockMetrics
import ai.nuphos.android.ui.components.NuphosChromeDefaults
import ai.nuphos.android.ui.components.NuphosPlainIconButton
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TextButton
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

/** Shares the composer's insets and tonal surface. Only the elapsed label ticks each second. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LiveVoiceCallBar(
    botName: String,
    faces: List<ChatFace>,
    phase: LiveVoicePhase,
    isMuted: Boolean,
    startedAt: Instant?,
    activeRequestText: String?,
    onMute: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val title = when {
        phase == LiveVoicePhase.Connecting -> R.string.live_voice_connecting
        phase == LiveVoicePhase.Reconnecting -> R.string.live_voice_reconnecting
        isMuted -> R.string.live_voice_muted
        phase == LiveVoicePhase.Speaking -> R.string.live_voice_speaking
        phase == LiveVoicePhase.Thinking -> R.string.live_voice_thinking
        else -> R.string.live_voice_listening
    }
    val detail = when {
        phase == LiveVoicePhase.Connecting -> stringResource(R.string.live_voice_calling, botName)
        phase == LiveVoicePhase.Reconnecting -> stringResource(R.string.live_voice_still_open)
        isMuted -> stringResource(R.string.live_voice_mic_off)
        phase == LiveVoicePhase.Speaking -> stringResource(R.string.live_voice_speak_to_interrupt)
        phase == LiveVoicePhase.Thinking -> activeRequestText?.takeIf { it.isNotEmpty() }
            ?: stringResource(R.string.live_voice_working_in_chat, botName)
        else -> stringResource(R.string.live_voice_talking_with, botName)
    }
    val accent by animateColorAsState(
        when {
            phase == LiveVoicePhase.Reconnecting -> colors.error
            isMuted -> colors.onSurfaceVariant
            phase == LiveVoicePhase.Thinking -> colors.tertiary
            else -> colors.primary
        }, motion.fastEffectsSpec(), label = "voice-status",
    )
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .padding(top = 6.dp, bottom = ComposerDockMetrics.BOTTOM_CLOSED_DP.dp).testTag("live-voice-bar"),
        shape = RoundedCornerShape(28.dp),
        color = NuphosChromeDefaults.containerColor(),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChatIcon(faces, botName, 36.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Spacer(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Text(stringResource(title), style = MaterialTheme.typography.labelLarge, color = colors.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).testTag("live-voice-status"))
                    startedAt?.let { Elapsed(it, colors.onSurfaceVariant) }
                }
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("live-voice-detail"))
            }
            val muteLabel = stringResource(if (isMuted) R.string.live_voice_unmute else R.string.live_voice_mute)
            FilledIconButton(
                onClick = onMute, shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(48.dp).testTag("live-voice-mute"),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isMuted) colors.primary else colors.secondaryContainer,
                    contentColor = if (isMuted) colors.onPrimary else colors.onSecondaryContainer,
                ),
            ) {
                Crossfade(isMuted, animationSpec = motion.fastEffectsSpec(), label = "voice-mic") { off ->
                    Icon(painterResource(if (off) R.drawable.live_voice_lucide_mic_off else R.drawable.composer_lucide_mic),
                        muteLabel, Modifier.size(22.dp))
                }
            }
            FilledIconButton(
                onClick = onEnd, shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(48.dp).testTag("live-voice-end"),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.error, contentColor = colors.onError),
            ) {
                Icon(painterResource(R.drawable.live_voice_lucide_phone_down),
                    stringResource(R.string.live_voice_end), Modifier.size(22.dp))
            }
        }
    }
}

/** How long the call has run, counting up each second: m:ss, and h:mm:ss past an hour. */
@Composable
private fun Elapsed(since: Instant, color: Color) {
    val seconds by produceState(0L, since) {
        while (true) {
            value = Duration.between(since, Instant.now()).seconds.coerceAtLeast(0)
            delay(1_000)
        }
    }
    val text = remember(seconds) {
        if (seconds >= 3_600) "%d:%02d:%02d".format(seconds / 3_600, seconds / 60 % 60, seconds % 60) else "%d:%02d".format(seconds / 60, seconds % 60)
    }
    Text(text, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = color, maxLines = 1,
        modifier = Modifier.testTag("live-voice-timer"))
}

/**
 * A banner above the composer when a call ended with a limit or an error (iOS `LiveVoiceNoticeBar`);
 * a denied microphone also offers the app's settings. Nothing for a call the person ended.
 */
@Composable
internal fun LiveVoiceNoticeBar(reason: LiveVoiceEnd, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val message = when (reason) {
        LiveVoiceEnd.Minutes -> stringResource(R.string.live_voice_minutes_used)
        LiveVoiceEnd.Limit -> stringResource(R.string.live_voice_too_long)
        LiveVoiceEnd.MicrophoneDenied -> stringResource(R.string.live_voice_mic_denied)
        LiveVoiceEnd.BotUnavailable -> stringResource(R.string.live_voice_bot_unavailable)
        // Android has no in-app purchase: a team without a subscription is told what the call needs.
        LiveVoiceEnd.SubscriptionRequired -> stringResource(R.string.shell_voice_subscription)
        is LiveVoiceEnd.Failed -> reason.message.ifEmpty { stringResource(R.string.live_voice_connect_failed) }
        LiveVoiceEnd.User -> return
    }
    val icon = when (reason) {
        LiveVoiceEnd.Minutes, LiveVoiceEnd.Limit -> R.drawable.ic_task_summary_clock
        LiveVoiceEnd.MicrophoneDenied -> R.drawable.live_voice_lucide_mic_off
        else -> R.drawable.task_circle_alert
    }
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("live-voice-notice"),
        shape = RoundedCornerShape(20.dp), color = colors.errorContainer, contentColor = colors.onErrorContainer,
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(icon), null, Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (reason == LiveVoiceEnd.MicrophoneDenied) {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                        modifier = Modifier.testTag("live-voice-notice-settings"),
                    ) {
                        Text(stringResource(R.string.live_voice_open_settings), color = colors.onErrorContainer,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            NuphosPlainIconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("live-voice-notice-dismiss")) {
                Icon(painterResource(R.drawable.dock_lucide_x), stringResource(R.string.live_voice_dismiss),
                    Modifier.size(20.dp), tint = colors.onErrorContainer)
            }
        }
    }
}
