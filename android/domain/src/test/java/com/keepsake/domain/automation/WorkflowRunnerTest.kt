package com.keepsake.domain.automation
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class WorkflowRunnerTest {
    private val store = FakeAutomationStore(); private val now = 1_000_000L
    private val rule = BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", now)
    private val facts = DocumentFacts("acct-a", "d1", category = "INSURANCE", dates = mapOf("expiration_date" to LocalDate.of(2026, 6, 15)), confirmedDates = setOf("expiration_date"))
    private val event = DomainEvent("e1", DomainEventType.EXTRACTED_FIELD_CONFIRMED, "acct-a", "document", "d1", now)
    private val match = RuleMatch(rule, event, facts, emptyList())
    private val runner = WorkflowRunner(store, AutomationPlanner(), RetryPolicy(3, 100L, 1_000L)) { ZoneId.of("UTC") }

    @Test fun `successful execution completes once and duplicate runs are ignored`() = runTest {
        assertNull(runner.run(event, match, now)); assertNull(runner.run(event, match, now))
        assertEquals(WorkflowState.COMPLETED, store.execution("acct-a", "exec:e1:r1")?.state)
        assertEquals(3, store.reminderList().size)
    }

    @Test fun `failures retry with backoff and success resumes a retrying execution`() = runTest {
        store.failReminderSaves = true
        val retryAt = runner.run(event, match, now)
        assertEquals(now + 100L, retryAt)
        assertEquals(WorkflowState.RETRYING, store.execution("acct-a", "exec:e1:r1")?.state)
        store.failReminderSaves = false
        assertNull(runner.run(event, match, retryAt!!))
        assertEquals(WorkflowState.COMPLETED, store.execution("acct-a", "exec:e1:r1")?.state)
        assertEquals(2, store.execution("acct-a", "exec:e1:r1")?.attemptCount)
    }
}
