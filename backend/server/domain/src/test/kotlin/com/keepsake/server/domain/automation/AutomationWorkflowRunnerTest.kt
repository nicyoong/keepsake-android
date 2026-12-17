package com.keepsake.server.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationWorkflowRunnerTest {
    private val repo = FakeAutomationRepository()
    private val now = 1_000_000L
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)
    private val facts = DocumentFacts("acct-a", "d1", "INSURANCE", dates = mapOf("expiration_date" to LocalDate.of(2026, 6, 15)), confirmedDates = setOf("expiration_date"))
    private val event = DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now)
    private val match = RuleMatch(rule, event, facts)
    private val runner = AutomationWorkflowRunner(repo)

    @Test
    fun `successful execution completes once and duplicate work is ignored`() {
        assertThat(runner.run(event, match, now, ZoneId.of("UTC"))).isNull()
        assertThat(runner.run(event, match, now, ZoneId.of("UTC"))).isNull()
        assertThat(repo.execution("acct-a", "e1:${rule.id}")?.state).isEqualTo(WorkflowState.COMPLETED)
        assertThat(repo.reminders("acct-a")).hasSize(3)
        assertThat(repo.audits("acct-a", 10)).isNotEmpty()
    }

    @Test
    fun `failed actions retry with backoff and success resumes`() {
        repo.failReminderSave = true
        val retryAt = runner.run(event, match, now, ZoneId.of("UTC"))
        assertThat(retryAt).isEqualTo(now + RetryPolicy.delayMs(1))
        assertThat(repo.execution("acct-a", "e1:${rule.id}")?.state).isEqualTo(WorkflowState.RETRYING)
        repo.failReminderSave = false
        assertThat(runner.run(event, match, retryAt!!, ZoneId.of("UTC"))).isNull()
        assertThat(repo.execution("acct-a", "e1:${rule.id}")?.state).isEqualTo(WorkflowState.COMPLETED)
        assertThat(repo.execution("acct-a", "e1:${rule.id}")?.attemptCount).isEqualTo(2)
    }
}
