package ai.nuphos.android.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import ai.nuphos.android.MainActivity
import ai.nuphos.android.NuphosApplication
import ai.nuphos.android.R
import ai.nuphos.android.data.NuphosApi
import ai.nuphos.android.model.AgentConversation
import ai.nuphos.android.model.botFace
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Entry point for the Firebase-free local real-time notification fallback used by self-built
 * `Nuphos M3E` sideload packages that ship without a proprietary `google-services.json`.
 */
object LocalPushMonitor {
    private const val PREFS_NAME = "nuphos.local_push"
    private const val KEY_ENABLED = "enabled"

    fun isAvailable(context: Context): Boolean =
        LocalPushMonitorPolicy.shouldOfferFallbackToggle(FirebaseApp.getApps(context.applicationContext).isNotEmpty())

    fun isEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(app: NuphosApplication, enabled: Boolean) {
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { putBoolean(KEY_ENABLED, enabled) }
        sync(app)
    }

    internal fun canRun(app: NuphosApplication): Boolean =
        LocalPushMonitorPolicy.shouldRunService(
            enabled = isEnabled(app),
            hasFirebase = FirebaseApp.getApps(app).isNotEmpty(),
            hasAccount = app.authSession.user != null && !app.authSession.token.isNullOrBlank(),
            aiAllowed = app.authSession.aiAllowed,
            hasNotificationPermission = app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )

    fun sync(app: NuphosApplication) {
        if (canRun(app)) {
            runCatching {
                ContextCompat.startForegroundService(app, Intent(app, LocalPushMonitorService::class.java))
            }
        } else {
            stop(app)
        }
    }

    fun stop(context: Context) {
        runCatching { context.applicationContext.stopService(Intent(context.applicationContext, LocalPushMonitorService::class.java)) }
    }
}

/**
 * Lightweight foreground monitor service (`dataSync`, silent `IMPORTANCE_MIN` status channel)
 * that polls channels, pending inbox decisions, and tasks while Firebase FCM is absent, posting
 * native notifications through [LocalNotifications.post] with avatar, summary, and deep-link target.
 */
class LocalPushMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? NuphosApplication ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!LocalPushMonitor.canRun(app)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(
            STATUS_NOTIFICATION_ID,
            buildStatusNotification(app),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        ensurePolling(app)
        return START_STICKY
    }

    // Android 15+ limits background dataSync time. A later foreground visit can restart us.
    override fun onTimeout(startId: Int, fgsType: Int) {
        monitorJob?.cancel()
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensurePolling(app: NuphosApplication) {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            var watermark = LocalPushMonitorPolicy.Watermark()
            var lastActivityAtMs = -RECENT_ACTIVITY_WINDOW_MS
            var trackedAccount: String? = null
            var cachedTeams: List<String> = emptyList()
            var lastTeamRefreshMs = -TEAM_REFRESH_MS

            while (isActive) {
                if (!LocalPushMonitor.canRun(app)) {
                    stopSelf()
                    return@launch
                }
                val token = app.tokenStore.read()
                val accountId = app.authSession.user?.id
                if (token.isNullOrBlank() || accountId.isNullOrBlank() || token != app.authSession.token) {
                    stopSelf()
                    return@launch
                }
                if (trackedAccount != accountId) {
                    trackedAccount = accountId
                    lastActivityAtMs = -RECENT_ACTIVITY_WINDOW_MS
                    watermark = LocalPushMonitorPolicy.Watermark()
                    cachedTeams = emptyList()
                    lastTeamRefreshMs = -TEAM_REFRESH_MS
                }

                try {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastTeamRefreshMs >= TEAM_REFRESH_MS) {
                        val teams = NuphosApi.teams(token)
                        cachedTeams = teams.map { it.id }
                        lastTeamRefreshMs = now
                    }
                    if (cachedTeams.isNotEmpty()) {
                        val snapshot = fetchSnapshot(token, cachedTeams)
                        ensureActive()
                        if (app.authSession.token != token || app.authSession.user?.id != accountId ||
                            !LocalPushMonitor.canRun(app)) continue
                        val (nextWatermark, alerts) = LocalPushMonitorPolicy.diff(
                            previous = watermark,
                            snapshot = snapshot,
                            accountId = accountId,
                            isAppForeground = app.pushNotifications.isForeground,
                            activeReading = app.pushNotifications.currentReading,
                            fallbackDecisionBody = { q ->
                                q.ifBlank { getString(R.string.local_push_decision_body) }
                            },
                            fallbackReplyBody = { getString(R.string.shell_notification_open_update) },
                            fallbackTaskBody = { getString(R.string.local_push_task_updated_body) },
                        )
                        watermark = nextWatermark
                        if (alerts.isNotEmpty()) {
                            lastActivityAtMs = SystemClock.elapsedRealtime()
                            for (alert in alerts) {
                                val face = alert.sender?.let { s ->
                                    NotificationAvatars.bitmap(app, s)?.let { bmp -> NotificationFace(s.name, bmp) }
                                }
                                app.localNotifications.post(
                                    target = alert.target,
                                    title = alert.title,
                                    body = alert.body,
                                    sender = face,
                                )
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: NuphosApi.Failure.Unauthorized) {
                    stopSelf()
                    return@launch
                } catch (_: Exception) {
                    // Transient network failures keep the watermark intact and retry on the next tick.
                }

                val recentlyActive = SystemClock.elapsedRealtime() - lastActivityAtMs < RECENT_ACTIVITY_WINDOW_MS
                val interval = LocalPushMonitorPolicy.pollIntervalMs(
                    isAppForeground = app.pushNotifications.isForeground,
                    hadActivityRecently = recentlyActive,
                )
                delay(interval)
            }
        }
    }

    private suspend fun fetchSnapshot(token: String, teamIds: List<String>): LocalPushMonitorPolicy.MonitorSnapshot {
        val channels = mutableListOf<LocalPushMonitorPolicy.ChannelItem>()
        val decisions = mutableListOf<LocalPushMonitorPolicy.DecisionItem>()
        val tasks = mutableListOf<LocalPushMonitorPolicy.TaskItem>()

        for (teamId in teamIds.take(MAX_MONITORED_TEAMS)) {
            val channelPage = monitorPage { NuphosApi.conversations(token, teamId, limit = 20, channels = true) }
            channelPage?.conversations.orEmpty().forEach { conv ->
                val resolvedTeam = conv.teamId ?: teamId
                val botFace = conv.faces?.botFace
                channels += LocalPushMonitorPolicy.ChannelItem(
                    teamId = resolvedTeam,
                    sessionId = conv.sessionId,
                    title = conv.displayTitle,
                    preview = conv.previewLine,
                    activitySeq = conv.activityWatermark(),
                    unread = conv.isUnreadFlag(),
                    lastMessageMine = conv.lastPost?.mine == true,
                    botAvatar = botFace?.agent?.avatar ?: conv.avatar,
                    botProvider = botFace?.agent?.provider ?: conv.agentRuntime,
                    botBackground = botFace?.agent?.avatarBackground ?: conv.avatarBackground,
                )
            }

            val decisionPage = monitorPage { NuphosApi.conversations(token, teamId, limit = 20, pendingDecision = true) }
            decisionPage?.conversations.orEmpty().forEach { conv ->
                val resolvedTeam = conv.teamId ?: teamId
                val botFace = conv.faces?.botFace
                conv.waitingOn?.let { req ->
                    decisions += LocalPushMonitorPolicy.DecisionItem(
                        teamId = resolvedTeam,
                        sessionId = conv.sessionId,
                        title = conv.displayTitle,
                        decisionId = req.id,
                        question = req.question,
                        botAvatar = botFace?.agent?.avatar ?: conv.avatar,
                        botProvider = botFace?.agent?.provider ?: conv.agentRuntime,
                        botBackground = botFace?.agent?.avatarBackground ?: conv.avatarBackground,
                    )
                }
            }

            val taskPage = monitorPage { NuphosApi.conversations(token, teamId, limit = 20, channels = false, bots = false) }
            taskPage?.conversations.orEmpty().forEach { conv ->
                if (conv.isChannel || conv.isBot || conv.isProject) return@forEach
                val resolvedTeam = conv.teamId ?: teamId
                tasks += LocalPushMonitorPolicy.TaskItem(
                    teamId = resolvedTeam,
                    sessionId = conv.sessionId,
                    title = conv.displayTitle,
                    activitySeq = conv.activityWatermark(),
                    unread = conv.isUnreadFlag(),
                    agentRuntime = conv.agentRuntime,
                )
            }
        }

        return LocalPushMonitorPolicy.MonitorSnapshot(
            channels = channels,
            decisions = decisions,
            tasks = tasks,
        )
    }

    private fun buildStatusNotification(context: Context): Notification {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            STATUS_CHANNEL,
            context.getString(R.string.local_push_status_channel),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }
        manager.createNotificationChannel(channel)
        val openHome = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, 0, openHome, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, STATUS_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.local_push_status_title))
            .setContentText(context.getString(R.string.local_push_status_body))
            .setContentIntent(tap)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun AgentConversation.activityWatermark(): Long {
        val seq = activitySeq?.numberValue?.toLong() ?: 0L
        return if (seq > 0L) seq else lastActiveAt.toEpochMilli()
    }

    private fun AgentConversation.isUnreadFlag(): Boolean {
        unread?.boolValue?.let { return it }
        val act = activitySeq?.numberValue?.toLong() ?: 0L
        val read = readSeq?.numberValue?.toLong() ?: 0L
        return act > read
    }

    companion object {
        const val STATUS_CHANNEL = "local_push_monitor_status"
        private const val STATUS_NOTIFICATION_ID = 41007
        private const val TEAM_REFRESH_MS = 5 * 60 * 1000L
        private const val RECENT_ACTIVITY_WINDOW_MS = 3 * 60 * 1000L
        private const val MAX_MONITORED_TEAMS = 5
    }
}

// A transient page failure must not block other teams. Cancellation and sign-out stop the entire poll.
internal inline fun <T> monitorPage(load: () -> T): T? = try {
    load()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (unauthorized: NuphosApi.Failure.Unauthorized) {
    throw unauthorized
} catch (_: NuphosApi.Failure) {
    null
} catch (_: java.io.IOException) {
    null
}
