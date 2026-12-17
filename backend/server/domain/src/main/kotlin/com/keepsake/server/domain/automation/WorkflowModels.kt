package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class WorkflowState { PENDING, RUNNING, COMPLETED, FAILED, RETRYING, CANCELLED, REQUIRES_REVIEW }

@Serializable
data class ExecutionRecord(
    val id: String, val accountId: String, val eventId: String, val ruleId: String,
    val ruleVersion: Int = 1, val state: WorkflowState = WorkflowState.PENDING,
    val attemptCount: Int = 0, val startedAt: Long? = null, val completedAt: Long? = null,
    val failure: String? = null, val nextAttemptAt: Long? = null,
    val resultReferences: List<String> = emptyList(),
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && eventId.isNotBlank() && ruleId.isNotBlank()) { "execution identity is required" }
        require(attemptCount >= 0) { "attempt count must not be negative" }
    }

    val terminal: Boolean get() = state in setOf(WorkflowState.COMPLETED, WorkflowState.FAILED, WorkflowState.CANCELLED)

    fun start(now: Long): ExecutionRecord = when (state) {
        WorkflowState.PENDING -> copy(state = WorkflowState.RUNNING, attemptCount = attemptCount + 1, startedAt = now)
        WorkflowState.RETRYING -> copy(state = WorkflowState.RUNNING, attemptCount = attemptCount + 1, startedAt = now)
        else -> throw IllegalArgumentException("workflow cannot start from $state")
    }
    fun complete(state: WorkflowState, now: Long, error: String? = null): ExecutionRecord {
        require(state in setOf(WorkflowState.COMPLETED, WorkflowState.FAILED, WorkflowState.RETRYING, WorkflowState.CANCELLED, WorkflowState.REQUIRES_REVIEW)) { "invalid workflow result" }
        return copy(
            state = state, completedAt = if (terminal) now else null, failure = error,
            nextAttemptAt = if (state == WorkflowState.RETRYING) error?.let { now } else null,
        )
    }
}

object RetryPolicy {
    fun canRetry(attempts: Int, maxAttempts: Int): Boolean = attempts < maxAttempts
    fun delayMs(attempts: Int, baseMs: Long = 60_000L, maxMs: Long = 3_600_000L): Long =
        (baseMs shl (attempts - 1).coerceAtLeast(0).coerceAtMost(20)).coerceAtMost(maxMs)
}
