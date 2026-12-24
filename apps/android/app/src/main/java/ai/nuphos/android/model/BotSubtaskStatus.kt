package ai.nuphos.android.model

import ai.nuphos.android.data.JsonValue
import ai.nuphos.android.session.AgentStore
import ai.nuphos.android.session.HistoryStatus
import ai.nuphos.android.session.RuntimeObservation

/**
 * Aggregated live background state of subtasks dispatched under a Bot (direct and nested).
 * Drives the real-time status badges on Home's Bot list rows and pinned Bot shelf.
 */
data class BotSubtaskStatus(
    val runningCount: Int = 0,
    val waitingCount: Int = 0,
    val latestActiveTitle: String? = null,
) {
    val activeCount: Int get() = runningCount + waitingCount
    val hasActive: Boolean get() = activeCount > 0

    companion object {
        val None = BotSubtaskStatus()

        fun index(conversations: List<AgentConversation>, teamId: String?) =
            BotChatFallback.TaskIndex(conversations.filter {
                !it.isArchived && (teamId == null || it.teamId == null || it.teamId == teamId)
            })

        fun of(
            row: AgentConversation,
            conversations: List<AgentConversation>,
            teamId: String? = null,
            now: Double = RuntimeObservation.now(),
            observationOf: (AgentConversation) -> HistoryStatus.Observation? = { null },
            runtimeOf: (AgentConversation) -> JsonValue? = { it.runtimeState },
        ): BotSubtaskStatus = of(row, index(conversations, teamId), now, observationOf, runtimeOf)

        fun of(
            row: AgentConversation,
            tasks: BotChatFallback.TaskIndex,
            now: Double,
            observationOf: (AgentConversation) -> HistoryStatus.Observation?,
            runtimeOf: (AgentConversation) -> JsonValue?,
        ): BotSubtaskStatus {
            val botId = if (row.isBot) row.sessionId else row.botId
            if (botId.isNullOrBlank()) return None
            val descendants = tasks.descendants(botId)
            if (descendants.isEmpty()) return None

            var running = 0
            var waiting = 0
            var latestWaiting: AgentConversation? = null
            var latestRunning: AgentConversation? = null

            for (task in descendants) {
                val runtime = runtimeOf(task) ?: task.runtimeState
                when (classify(task, runtime, observationOf(task), now)) {
                    AgentStore.TaskState.Waiting -> {
                        waiting++
                        if (latestWaiting == null || task.lastActiveAt > latestWaiting.lastActiveAt) {
                            latestWaiting = task
                        }
                    }
                    AgentStore.TaskState.Running -> {
                        running++
                        if (latestRunning == null || task.lastActiveAt > latestRunning.lastActiveAt) {
                            latestRunning = task
                        }
                    }
                    AgentStore.TaskState.Idle -> Unit
                }
            }

            if (running == 0 && waiting == 0) return None
            val featured = latestRunning ?: latestWaiting
            val title = featured?.title?.trim()?.takeIf { it.isNotEmpty() }
            return BotSubtaskStatus(
                runningCount = running,
                waitingCount = waiting,
                latestActiveTitle = title,
            )
        }

        private val idleStates = setOf("idle", "dormant", "interrupted")

        internal fun classify(
            task: AgentConversation,
            runtime: JsonValue?,
            observation: HistoryStatus.Observation?,
            now: Double,
        ): AgentStore.TaskState {
            if (task.isWaiting || RuntimeObservation.holdsRequest(runtime)) {
                return AgentStore.TaskState.Waiting
            }
            val freshObservation = observation?.takeIf { it.runtime.fresh(now) }
            if (freshObservation != null) {
                val snap = freshObservation.runtime.snapshot
                if (snap["schemaVersion"]?.numberValue == 2.0) {
                    val state = snap["state"]?.stringValue
                    val phase = freshObservation.runtime.phase
                    if (phase == "resume_disconnected") return AgentStore.TaskState.Idle
                    if (state == "active" || freshObservation.activeRun || phase == "background_tools") {
                        return AgentStore.TaskState.Running
                    }
                    if (state in idleStates) {
                        return AgentStore.TaskState.Idle
                    }
                }
            }
            val isNativeRuntime = task.agentRuntime != null && task.agentRuntime != "nuphos"
            if (runtime != null) {
                val phase = runtime["phase"]?.stringValue
                if (phase == "resume_disconnected") return AgentStore.TaskState.Idle
                if (RuntimeObservation.turnActive(runtime) || phase == "background_tools") {
                    return AgentStore.TaskState.Running
                }
                val state = runtime["state"]?.stringValue
                if (isNativeRuntime && state in idleStates) {
                    return AgentStore.TaskState.Idle
                }
            }
            val hasActiveRun = task.activeRun != null && task.activeRun != JsonValue.Null
            return if (hasActiveRun && (!isNativeRuntime || runtime == null)) {
                AgentStore.TaskState.Running
            } else {
                AgentStore.TaskState.Idle
            }
        }
    }
}
