package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationWorkflowModelsTest {
    @Test
    fun `workflow attempts retry delays and terminal cancellation are bounded`() {
        val execution = ExecutionRecord("exec1", "acct-a", "e1", "r1")
        val running = execution.start(10L)
        assertThat(running.attemptCount).isEqualTo(1)
        val retrying = running.copy(state = WorkflowState.RETRYING, failure = "timeout").start(20L)
        assertThat(retrying.attemptCount).isEqualTo(2)
        assertThat(retrying.complete(WorkflowState.COMPLETED, 30L).terminal).isTrue()
        assertThat(RetryPolicy.canRetry(2, 3)).isTrue()
        assertThat(RetryPolicy.canRetry(3, 3)).isFalse()
        assertThat(RetryPolicy.delayMs(2, 100L, 250L)).isEqualTo(200L)
        assertThatThrownBy { running.start(40L) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
