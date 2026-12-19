package com.keepsake.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class WorkflowState {
    PENDING, SCHEDULED, RUNNING, COMPLETED, FAILED, RETRYING, CANCELLED, REQUIRES_REVIEW,
}

@Serializable
data class WorkflowExecution(
    val id: String, val accountId: String, val eventId: String?, val ruleId: String?,
    val ruleVersion: Int = 1, val state: WorkflowState = WorkflowState.PENDING,
    val attemptCount: Int = 0, val scheduledAt: Long? = null, val startedAt: Long? = null,
    val completedAt: Long? = null, val failure: String? = null, val nextAttemptAt: Long? = null,
    val idempotencyKey: String, val resultReferences: List<String> = emptyList(),
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && idempotencyKey.isNotBlank()) { "workflow identity is required" }
        require(attemptCount >= 0) { "attempt count must not be negative" }
    }

    val isTerminal: Boolean get() = state in TERMINAL
    fun transition(next: WorkflowState, at: Long, error: String? = null): WorkflowExecution {
        require(next in ALLOWED.getValue(state)) { "workflow cannot move from $state to $next" }
        return copy(
            state = next,
            attemptCount = if (next == WorkflowState.RUNNING) attemptCount + 1 else attemptCount,
            startedAt = if (next == WorkflowState.RUNNING) at else startedAt,
            completedAt = if (next in TERMINAL) at else completedAt,
            failure = if (next in setOf(WorkflowState.FAILED, WorkflowState.RETRYING)) error else failure,
            nextAttemptAt = if (next == WorkflowState.RETRYING) at else null,
        )
    }
    fun withResult(reference: String): WorkflowExecution = copy(resultReferences = resultReferences + reference)

    companion object {
        val TERMINAL = setOf(WorkflowState.COMPLETED, WorkflowState.CANCELLED, WorkflowState.FAILED)
        val ALLOWED: Map<WorkflowState, Set<WorkflowState>> = mapOf(
            WorkflowState.PENDING to setOf(WorkflowState.SCHEDULED, WorkflowState.RUNNING, WorkflowState.CANCELLED),
            WorkflowState.SCHEDULED to setOf(WorkflowState.RUNNING, WorkflowState.CANCELLED, WorkflowState.FAILED),
            WorkflowState.RUNNING to setOf(
                WorkflowState.COMPLETED, WorkflowState.FAILED, WorkflowState.RETRYING,
                WorkflowState.CANCELLED, WorkflowState.REQUIRES_REVIEW,
            ),
            WorkflowState.RETRYING to setOf(WorkflowState.RUNNING, WorkflowState.FAILED, WorkflowState.CANCELLED),
            WorkflowState.FAILED to emptySet(), WorkflowState.COMPLETED to emptySet(), WorkflowState.CANCELLED to emptySet(),
            WorkflowState.REQUIRES_REVIEW to setOf(WorkflowState.RUNNING, WorkflowState.CANCELLED, WorkflowState.COMPLETED),
        )
    }
}

/** Bounded retry policy with capped exponential backoff. */
data class RetryPolicy(
    val maxAttempts: Int = 3, val baseDelayMs: Long = 60_000L, val maxDelayMs: Long = 3_600_000L,
) {
    init {
        require(maxAttempts in 1..10) { "max attempts must be between 1 and 10" }
        require(baseDelayMs > 0 && maxDelayMs >= baseDelayMs) { "retry delay is invalid" }
    }
    fun canRetry(attempts: Int): Boolean = attempts < maxAttempts
    fun nextDelayMs(attempts: Int): Long =
        (baseDelayMs shl (attempts - 1).coerceAtLeast(0).coerceAtMost(20)).coerceAtMost(maxDelayMs)
}
