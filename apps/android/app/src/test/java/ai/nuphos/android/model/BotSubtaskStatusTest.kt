package ai.nuphos.android.model

import ai.nuphos.android.data.JsonValue
import ai.nuphos.android.session.HistoryStatus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BotSubtaskStatusTest {
    private val botChannel = AgentConversation(
        sessionId = "chan-1",
        title = "Venus",
        kind = "channel",
        faces = listOf(
            ChatFace(
                id = "bot-1",
                name = "Venus",
                agent = ChatFace.Agent(avatar = "07-ada", provider = "antigravity"),
            ),
        ),
        teamId = "team-a",
    )

    private val botOnly = AgentConversation(
        sessionId = "bot-1",
        title = "Venus",
        avatar = "07-ada",
        agentRuntime = "antigravity",
        teamId = "team-a",
    )

    private val groupChannel = AgentConversation(
        sessionId = "group-1",
        title = "Engineering",
        kind = "channel",
        group = true,
        faces = listOf(
            ChatFace(
                id = "bot-1",
                name = "Venus",
                agent = ChatFace.Agent(avatar = "07-ada", provider = "antigravity"),
            ),
        ),
        teamId = "team-a",
    )

    @Test
    fun aggregatesDirectAndRecursiveSubtasks() {
        val now = 100.0
        val directRunning = AgentConversation(
            sessionId = "task-1",
            title = "Build release",
            parentSessionId = "bot-1",
            agentRuntime = "antigravity",
            teamId = "team-a",
            lastActiveAt = Instant.parse("2026-12-23T06:00:00Z"),
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"active","phase":"working"}"""),
        )
        val nestedRunning = AgentConversation(
            sessionId = "task-2",
            title = "Verify emulator",
            parentSessionId = "task-1",
            agentRuntime = "antigravity",
            teamId = "team-a",
            lastActiveAt = Instant.parse("2026-12-23T06:05:00Z"),
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"idle","phase":"background_tools"}"""),
        )
        val nestedWaiting = AgentConversation(
            sessionId = "task-3",
            title = "Approve deploy",
            parentSessionId = "task-2",
            agentRuntime = "codex",
            teamId = "team-a",
            lastActiveAt = Instant.parse("2026-12-23T06:06:00Z"),
            inputRequests = listOf(InputRequest("Ship now?")),
        )
        val idleTask = AgentConversation(
            sessionId = "task-4",
            title = "Old task",
            parentSessionId = "bot-1",
            agentRuntime = "antigravity",
            teamId = "team-a",
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"idle","phase":"idle"}"""),
        )
        val unrelated = AgentConversation(
            sessionId = "task-other",
            title = "Other bot task",
            parentSessionId = "bot-2",
            agentRuntime = "nuphos",
            teamId = "team-a",
            activeRun = JsonValue.obj("streamId" to JsonValue.Str("s1")),
        )
        val all = listOf(directRunning, nestedRunning, nestedWaiting, idleTask, unrelated)
        val observations = all.associateWith { HistoryStatus.observe(it, at = 98.0) }

        val status = BotSubtaskStatus.of(
            row = botChannel,
            conversations = all,
            teamId = "team-a",
            now = now,
            observationOf = observations::get,
        )

        assertTrue(status.hasActive)
        assertEquals(2, status.runningCount)
        assertEquals(1, status.waitingCount)
        assertEquals(3, status.activeCount)
        assertEquals("Verify emulator", status.latestActiveTitle)

        // Works identically when the row is a Bot without a channel yet.
        val fromBot = BotSubtaskStatus.of(
            row = botOnly,
            conversations = all,
            teamId = "team-a",
            now = now,
            observationOf = observations::get,
        )
        assertEquals(status, fromBot)
    }

    @Test
    fun groupChatsAndIdleBotsReturnNone() {
        val running = AgentConversation(
            sessionId = "task-1",
            parentSessionId = "bot-1",
            agentRuntime = "nuphos",
            teamId = "team-a",
            activeRun = JsonValue.obj("streamId" to JsonValue.Str("s1")),
        )
        assertEquals(BotSubtaskStatus.None, BotSubtaskStatus.of(groupChannel, listOf(running), teamId = "team-a"))

        val idle = AgentConversation(
            sessionId = "task-2",
            parentSessionId = "bot-1",
            agentRuntime = "antigravity",
            teamId = "team-a",
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"idle","phase":"idle"}"""),
        )
        val result = BotSubtaskStatus.of(botChannel, listOf(idle), teamId = "team-a")
        assertFalse(result.hasActive)
        assertNull(result.latestActiveTitle)
    }

    @Test
    fun ignoresArchivedOtherTeamDisconnectedAndSnoozedSubtasks() {
        val archived = AgentConversation(
            sessionId = "t-archived",
            parentSessionId = "bot-1",
            archivedAt = Instant.parse("2026-12-23T05:00:00Z"),
            agentRuntime = "nuphos",
            teamId = "team-a",
            activeRun = JsonValue.obj("streamId" to JsonValue.Str("s1")),
        )
        val otherTeam = AgentConversation(
            sessionId = "t-other-team",
            parentSessionId = "bot-1",
            agentRuntime = "nuphos",
            teamId = "team-b",
            activeRun = JsonValue.obj("streamId" to JsonValue.Str("s2")),
        )
        val disconnected = AgentConversation(
            sessionId = "t-disconnected",
            parentSessionId = "bot-1",
            agentRuntime = "codex",
            teamId = "team-a",
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"active","phase":"resume_disconnected"}"""),
            activeRun = JsonValue.obj("streamId" to JsonValue.Str("stale")),
        )
        val snoozed = AgentConversation(
            sessionId = "t-snoozed",
            parentSessionId = "bot-1",
            agentRuntime = "codex",
            teamId = "team-a",
            inputRequests = listOf(InputRequest("Later", snoozedUntil = "2999-01-01T00:00:00Z")),
        )

        val status = BotSubtaskStatus.of(
            row = botChannel,
            conversations = listOf(archived, otherTeam, disconnected, snoozed),
            teamId = "team-a",
            now = 100.0,
        )
        assertEquals(BotSubtaskStatus.None, status)
    }

    @Test
    fun countsRuntimeHeldRequestAsWaitingRatherThanRunning() {
        val held = AgentConversation(
            sessionId = "t-held",
            title = "Needs approval",
            parentSessionId = "bot-1",
            agentRuntime = "antigravity",
            teamId = "team-a",
            runtimeState = JsonValue.parse("""{"schemaVersion":2,"state":"active","phase":"working","requests":[{"id":"r1"}]}"""),
        )
        val status = BotSubtaskStatus.of(botChannel, listOf(held), teamId = "team-a", now = 100.0)
        assertEquals(0, status.runningCount)
        assertEquals(1, status.waitingCount)
        assertEquals("Needs approval", status.latestActiveTitle)
    }
}
