package ai.nuphos.android.notifications

import ai.nuphos.android.model.BotAvatars
import ai.nuphos.android.model.RuntimeIdentity

/**
 * Pure watermark, deduplication, and trigger policy for the Firebase-free local real-time monitor
 * ([LocalPushMonitorService]). Kept free of Android framework calls for deterministic unit testing.
 */
internal object LocalPushMonitorPolicy {
    const val FOREGROUND_POLL_MS = 30_000L
    const val BACKGROUND_ACTIVE_POLL_MS = 12_000L
    const val BACKGROUND_IDLE_POLL_MS = 25_000L
    private const val MAX_DECISION_HISTORY = 500

    data class ChannelItem(
        val teamId: String,
        val sessionId: String,
        val title: String,
        val preview: String?,
        val activitySeq: Long,
        val unread: Boolean,
        val lastMessageMine: Boolean = false,
        val botAvatar: String? = null,
        val botProvider: String? = null,
        val botBackground: String? = null,
    )

    data class DecisionItem(
        val teamId: String,
        val sessionId: String,
        val title: String,
        val decisionId: String,
        val question: String,
        val botAvatar: String? = null,
        val botProvider: String? = null,
        val botBackground: String? = null,
    )

    data class TaskItem(
        val teamId: String,
        val sessionId: String,
        val title: String,
        val activitySeq: Long,
        val unread: Boolean,
        val agentRuntime: String? = null,
    )

    data class MonitorSnapshot(
        val channels: List<ChannelItem> = emptyList(),
        val decisions: List<DecisionItem> = emptyList(),
        val tasks: List<TaskItem> = emptyList(),
    )

    data class Watermark(
        val seeded: Boolean = false,
        val channelSeqs: Map<String, Long> = emptyMap(),
        val notifiedDecisions: LinkedHashSet<String> = LinkedHashSet(),
        val taskSeqs: Map<String, Long> = emptyMap(),
    )

    enum class AlertKind { ChannelReply, PendingDecision, TaskUpdate }

    data class PendingAlert(
        val kind: AlertKind,
        val target: LocalNotificationTarget,
        val title: String,
        val body: String,
        val sender: NotificationSender?,
    )

    /** Offers the Firebase-free fallback toggle whenever Firebase is absent (e.g. sideload M3E build). */
    fun shouldOfferFallbackToggle(hasFirebase: Boolean): Boolean = !hasFirebase

    /** Runs the lightweight monitor service only when opted-in, authenticated, consented, and permitted. */
    fun shouldRunService(
        enabled: Boolean,
        hasFirebase: Boolean,
        hasAccount: Boolean,
        aiAllowed: Boolean,
        hasNotificationPermission: Boolean,
    ): Boolean = enabled && !hasFirebase && hasAccount && aiAllowed && hasNotificationPermission

    /** Adaptive poll interval: responsive when backgrounded after activity, conservative when idle or foreground. */
    fun pollIntervalMs(isAppForeground: Boolean, hadActivityRecently: Boolean): Long = when {
        isAppForeground -> FOREGROUND_POLL_MS
        hadActivityRecently -> BACKGROUND_ACTIVE_POLL_MS
        else -> BACKGROUND_IDLE_POLL_MS
    }

    /**
     * Compares [snapshot] against [previous] and returns the updated [Watermark] together with new
     * alerts to post. The very first poll (`!previous.seeded`) records the baseline without emitting
     * historical notifications.
     */
    fun diff(
        previous: Watermark,
        snapshot: MonitorSnapshot,
        accountId: String,
        isAppForeground: Boolean,
        activeReading: LocalNotificationTarget?,
        fallbackDecisionBody: (String) -> String = { q -> q.ifBlank { "Needs your input" } },
        fallbackReplyBody: () -> String = { "New message" },
        fallbackTaskBody: () -> String = { "Task updated" },
    ): Pair<Watermark, List<PendingAlert>> {
        val nextChannelSeqs = previous.channelSeqs.toMutableMap()
        val nextDecisions = LinkedHashSet(previous.notifiedDecisions)
        val nextTaskSeqs = previous.taskSeqs.toMutableMap()

        if (!previous.seeded) {
            snapshot.channels.forEach { ch ->
                val prev = nextChannelSeqs[ch.sessionId] ?: 0L
                if (ch.activitySeq > prev) nextChannelSeqs[ch.sessionId] = ch.activitySeq
            }
            snapshot.decisions.forEach { d -> nextDecisions.add(d.decisionId) }
            snapshot.tasks.forEach { t ->
                val prev = nextTaskSeqs[t.sessionId] ?: 0L
                if (t.activitySeq > prev) nextTaskSeqs[t.sessionId] = t.activitySeq
            }
            trimDecisions(nextDecisions)
            return Watermark(
                seeded = true,
                channelSeqs = nextChannelSeqs,
                notifiedDecisions = nextDecisions,
                taskSeqs = nextTaskSeqs,
            ) to emptyList()
        }

        val alerts = mutableListOf<PendingAlert>()
        val alertedSessions = mutableSetOf<String>()

        // 1. New pending decisions / approvals (Inbox)
        for (decision in snapshot.decisions) {
            if (decision.decisionId in nextDecisions) continue
            nextDecisions.add(decision.decisionId)
            val target = LocalNotificationTarget.from(accountId, decision.teamId, decision.sessionId) ?: continue
            if (PushBindingPolicy.isReading(isAppForeground, activeReading, target)) continue
            alertedSessions += decision.sessionId
            alerts += PendingAlert(
                kind = AlertKind.PendingDecision,
                target = target,
                title = decision.title.ifBlank { "Nuphos" }.take(100),
                body = fallbackDecisionBody(decision.question).take(200),
                sender = senderFor(
                    name = decision.title,
                    botAvatar = decision.botAvatar,
                    botProvider = decision.botProvider,
                    botBackground = decision.botBackground,
                    taskProvider = null,
                ),
            )
        }

        // 2. New Bot / channel replies
        for (channel in snapshot.channels) {
            val prevSeq = nextChannelSeqs[channel.sessionId] ?: 0L
            if (channel.activitySeq > prevSeq) {
                nextChannelSeqs[channel.sessionId] = channel.activitySeq
                if (channel.unread && !channel.lastMessageMine && channel.sessionId !in alertedSessions) {
                    val target = LocalNotificationTarget.from(accountId, channel.teamId, channel.sessionId) ?: continue
                    if (!PushBindingPolicy.isReading(isAppForeground, activeReading, target)) {
                        alertedSessions += channel.sessionId
                        alerts += PendingAlert(
                            kind = AlertKind.ChannelReply,
                            target = target,
                            title = channel.title.ifBlank { "Nuphos" }.take(100),
                            body = channel.preview?.takeIf { it.isNotBlank() }?.take(200) ?: fallbackReplyBody(),
                            sender = senderFor(
                                name = channel.title,
                                botAvatar = channel.botAvatar,
                                botProvider = channel.botProvider,
                                botBackground = channel.botBackground,
                                taskProvider = null,
                            ),
                        )
                    }
                }
            }
        }

        // 3. Sub-task completions or updates
        for (task in snapshot.tasks) {
            val prevSeq = nextTaskSeqs[task.sessionId] ?: 0L
            if (task.activitySeq > prevSeq) {
                nextTaskSeqs[task.sessionId] = task.activitySeq
                if (task.unread && task.sessionId !in alertedSessions) {
                    val target = LocalNotificationTarget.from(accountId, task.teamId, task.sessionId) ?: continue
                    if (!PushBindingPolicy.isReading(isAppForeground, activeReading, target)) {
                        alertedSessions += task.sessionId
                        alerts += PendingAlert(
                            kind = AlertKind.TaskUpdate,
                            target = target,
                            title = task.title.ifBlank { "Nuphos" }.take(100),
                            body = fallbackTaskBody(),
                            sender = senderFor(
                                name = task.title,
                                botAvatar = null,
                                botProvider = null,
                                botBackground = null,
                                taskProvider = task.agentRuntime,
                            ),
                        )
                    }
                }
            }
        }

        trimDecisions(nextDecisions)
        return Watermark(
            seeded = true,
            channelSeqs = nextChannelSeqs,
            notifiedDecisions = nextDecisions,
            taskSeqs = nextTaskSeqs,
        ) to alerts
    }

    private fun trimDecisions(set: LinkedHashSet<String>) {
        while (set.size > MAX_DECISION_HISTORY) {
            val first = set.iterator().next()
            set.remove(first)
        }
    }

    private fun senderFor(
        name: String,
        botAvatar: String?,
        botProvider: String?,
        botBackground: String?,
        taskProvider: String?,
    ): NotificationSender? {
        val cleanName = name.trim().takeIf { it.isNotEmpty() }?.take(100) ?: return null
        if (botAvatar != null) {
            val file = BotAvatars.named(botAvatar) ?: return null
            val provider = botProvider?.takeIf { RuntimeIdentity.logo(it) != null }
            return NotificationSender(cleanName, file, provider, botBackground)
        }
        val provider = taskProvider?.takeIf { RuntimeIdentity.logo(it) != null } ?: return null
        return NotificationSender(cleanName, null, provider)
    }
}
