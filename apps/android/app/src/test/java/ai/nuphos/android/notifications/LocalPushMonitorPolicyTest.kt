package ai.nuphos.android.notifications

import ai.nuphos.android.data.NuphosApi
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPushMonitorPolicyTest {
    private val account = "507f1f77bcf86cd799439011"
    private val team = "507f1f77bcf86cd799439022"

    @Test
    fun oneUnavailablePageDoesNotMaskCancellationOrInvalidCredentials() {
        assertNull(monitorPage<String> { throw java.io.IOException() })
        assertNull(monitorPage<String> { throw NuphosApi.Failure.Http(503, null) })
        assertThrows(CancellationException::class.java) { monitorPage<Unit> { throw CancellationException() } }
        assertThrows(NuphosApi.Failure.Unauthorized::class.java) {
            monitorPage<Unit> { throw NuphosApi.Failure.Unauthorized }
        }
    }

    @Test
    fun firstPollSeedsBaselineWithoutFloodingHistory() {
        val snapshot = LocalPushMonitorPolicy.MonitorSnapshot(
            channels = listOf(
                LocalPushMonitorPolicy.ChannelItem(team, "ch-1", "Venus", "Old reply", activitySeq = 10, unread = true),
            ),
            decisions = listOf(
                LocalPushMonitorPolicy.DecisionItem(team, "task-1", "Deploy", "dec-1", "Approve deploy?"),
            ),
            tasks = listOf(
                LocalPushMonitorPolicy.TaskItem(team, "task-2", "Build APK", activitySeq = 5, unread = true),
            ),
        )
        val (wm, alerts) = LocalPushMonitorPolicy.diff(
            previous = LocalPushMonitorPolicy.Watermark(),
            snapshot = snapshot,
            accountId = account,
            isAppForeground = false,
            activeReading = null,
        )
        assertTrue(wm.seeded)
        assertTrue(alerts.isEmpty())
        assertEquals(10L, wm.channelSeqs["ch-1"])
        assertTrue("dec-1" in wm.notifiedDecisions)
        assertEquals(5L, wm.taskSeqs["task-2"])
    }

    @Test
    fun emitsNewChannelDecisionAndTaskAlertsOnceAndDeduplicates() {
        val baseline = LocalPushMonitorPolicy.Watermark(
            seeded = true,
            channelSeqs = mapOf("ch-1" to 10L),
            notifiedDecisions = linkedSetOf("dec-1"),
            taskSeqs = mapOf("task-2" to 5L),
        )
        val nextSnapshot = LocalPushMonitorPolicy.MonitorSnapshot(
            channels = listOf(
                // New bot reply
                LocalPushMonitorPolicy.ChannelItem(team, "ch-1", "Venus", "Build finished!", activitySeq = 11, unread = true, botAvatar = "05", botProvider = "claude-code"),
                // Own message should not notify
                LocalPushMonitorPolicy.ChannelItem(team, "ch-2", "Worker", "My own msg", activitySeq = 3, unread = true, lastMessageMine = true),
            ),
            decisions = listOf(
                // Already notified
                LocalPushMonitorPolicy.DecisionItem(team, "task-1", "Deploy", "dec-1", "Approve deploy?"),
                // Brand new decision
                LocalPushMonitorPolicy.DecisionItem(team, "task-3", "Release", "dec-2", "Ship 1.0.6?"),
            ),
            tasks = listOf(
                // Subtask updated
                LocalPushMonitorPolicy.TaskItem(team, "task-2", "Build APK", activitySeq = 6, unread = true, agentRuntime = "claude-code"),
            ),
        )
        val (wm2, alerts) = LocalPushMonitorPolicy.diff(
            previous = baseline,
            snapshot = nextSnapshot,
            accountId = account,
            isAppForeground = false,
            activeReading = null,
        )
        assertEquals(3, alerts.size)
        assertEquals(LocalPushMonitorPolicy.AlertKind.PendingDecision, alerts[0].kind)
        assertEquals("Ship 1.0.6?", alerts[0].body)
        assertEquals(LocalPushMonitorPolicy.AlertKind.ChannelReply, alerts[1].kind)
        assertEquals("Build finished!", alerts[1].body)
        assertEquals(LocalPushMonitorPolicy.AlertKind.TaskUpdate, alerts[2].kind)

        // Polling the exact same snapshot again produces zero duplicates.
        val (_, repeatAlerts) = LocalPushMonitorPolicy.diff(
            previous = wm2,
            snapshot = nextSnapshot,
            accountId = account,
            isAppForeground = false,
            activeReading = null,
        )
        assertTrue(repeatAlerts.isEmpty())
    }

    @Test
    fun suppressesAlertsOnlyForSessionCurrentlyBeingReadInForeground() {
        val baseline = LocalPushMonitorPolicy.Watermark(seeded = true, channelSeqs = mapOf("ch-1" to 1L, "ch-2" to 1L))
        val snapshot = LocalPushMonitorPolicy.MonitorSnapshot(
            channels = listOf(
                LocalPushMonitorPolicy.ChannelItem(team, "ch-1", "Venus", "Here now", activitySeq = 2, unread = true),
                LocalPushMonitorPolicy.ChannelItem(team, "ch-2", "Whale", "In another chat", activitySeq = 2, unread = true),
            ),
        )
        val readingVenus = LocalNotificationTarget.from(account, team, "ch-1")
        val (_, alerts) = LocalPushMonitorPolicy.diff(
            previous = baseline,
            snapshot = snapshot,
            accountId = account,
            isAppForeground = true,
            activeReading = readingVenus,
        )
        assertEquals(1, alerts.size)
        assertEquals("ch-2", alerts[0].target.sessionId)
    }

    @Test
    fun toggleVisibilityAndServiceGateRespectFirebaseAndPermissions() {
        assertTrue(LocalPushMonitorPolicy.shouldOfferFallbackToggle(hasFirebase = false))
        assertFalse(LocalPushMonitorPolicy.shouldOfferFallbackToggle(hasFirebase = true))

        assertTrue(
            LocalPushMonitorPolicy.shouldRunService(
                enabled = true,
                hasFirebase = false,
                hasAccount = true,
                aiAllowed = true,
                hasNotificationPermission = true,
            ),
        )
        assertFalse(
            LocalPushMonitorPolicy.shouldRunService(
                enabled = false,
                hasFirebase = false,
                hasAccount = true,
                aiAllowed = true,
                hasNotificationPermission = true,
            ),
        )
        assertFalse(
            LocalPushMonitorPolicy.shouldRunService(
                enabled = true,
                hasFirebase = true,
                hasAccount = true,
                aiAllowed = true,
                hasNotificationPermission = true,
            ),
        )
        assertFalse(
            LocalPushMonitorPolicy.shouldRunService(
                enabled = true,
                hasFirebase = false,
                hasAccount = true,
                aiAllowed = true,
                hasNotificationPermission = false,
            ),
        )
        assertTrue(
            LocalPushMonitorPolicy.pollIntervalMs(isAppForeground = false, hadActivityRecently = true) <
                LocalPushMonitorPolicy.pollIntervalMs(isAppForeground = false, hadActivityRecently = false),
        )
    }
}
