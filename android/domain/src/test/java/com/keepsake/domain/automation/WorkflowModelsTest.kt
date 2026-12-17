package com.keepsake.domain.automation

import org.junit.Assert.*
import org.junit.Test

class WorkflowModelsTest {
    private val execution = WorkflowExecution("w1", "acct-a", "e1", "r1", idempotencyKey = "e1:r1")

    @Test fun `workflow follows explicit transitions and tracks attempts`() {
        val running = execution.transition(WorkflowState.RUNNING, 10L); assertEquals(1, running.attemptCount)
        val retrying = running.transition(WorkflowState.RETRYING, 20L, "timeout"); assertEquals(20L, retrying.nextAttemptAt)
        val second = retrying.transition(WorkflowState.RUNNING, 30L); assertEquals(2, second.attemptCount)
        val done = second.transition(WorkflowState.COMPLETED, 40L)
        assertTrue(done.isTerminal); assertEquals(40L, done.completedAt); assertEquals(listOf("ref"), done.withResult("ref").resultReferences)
    }

    @Test fun `illegal transitions cancelled work and retry bounds are enforced`() {
        assertThrows(IllegalArgumentException::class.java) { execution.transition(WorkflowState.COMPLETED, 10L) }
        val cancelled = execution.transition(WorkflowState.CANCELLED, 10L)
        assertThrows(IllegalArgumentException::class.java) { cancelled.transition(WorkflowState.RUNNING, 20L) }
        val policy = RetryPolicy(maxAttempts = 3, baseDelayMs = 100L, maxDelayMs = 250L)
        assertEquals(100L, policy.nextDelayMs(1)); assertEquals(200L, policy.nextDelayMs(2)); assertEquals(250L, policy.nextDelayMs(3))
        assertTrue(policy.canRetry(2)); assertFalse(policy.canRetry(3)); assertThrows(IllegalArgumentException::class.java) { RetryPolicy(maxAttempts = 0) }
    }
}
