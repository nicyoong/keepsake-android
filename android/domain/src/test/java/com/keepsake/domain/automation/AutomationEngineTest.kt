package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AutomationEngineTest {
    private val store = FakeAutomationStore(); private val facts = FakeFactsProvider(); private var now = 1_000_000L
    private val engine = AutomationEngine(store, facts, { now }, { ZoneId.of("UTC") })
    private val policy = DocumentFacts("acct-a", "d1", category = "INSURANCE", fieldTypes = setOf("expiration_date"), confirmedFieldTypes = setOf("expiration_date"), dates = mapOf("expiration_date" to LocalDate.of(2026, 6, 15)), confirmedDates = setOf("expiration_date"))
    private fun event(id: String = "e1", accountId: String = "acct-a") = DomainEvent(id, DomainEventType.EXTRACTED_FIELD_CONFIRMED, accountId, "document", "d1", now, payload = mapOf("fieldId" to "f1", "fieldName" to "expiration_date"))

    @Test fun `confirmed event creates reminders and duplicate delivery is ignored`() = runTest {
        store.saveRule(BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", now))
        facts.facts["acct-a" to "d1"] = policy
        assertTrue(engine.publish(event())); assertEquals(1, engine.processPending()); assertEquals(3, store.reminderList().size)
        assertFalse(engine.publish(event())); assertEquals(0, engine.processPending()); assertEquals(3, store.reminderList().size)
        assertEquals(WorkflowState.COMPLETED, store.execution("acct-a", "exec:e1:r1")?.state)
    }

    @Test fun `other accounts and malformed events are isolated`() = runTest {
        store.saveRule(BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", now))
        facts.facts["acct-b" to "d1"] = policy.copy(accountId = "acct-b")
        engine.publish(event("e2", "acct-b")); engine.processPending()
        assertTrue(store.reminderList().isEmpty()); assertTrue(store.executions("acct-b", 10).isEmpty())
        store.enqueueEvent(DomainEvent("e3", DomainEventType.TIMELINE_EVENT_CREATED, "acct-a", "document", "d1", now))
        engine.processPending()
        assertTrue(store.storedAudits().any { it.phase == "EVENT_REJECTED" && it.accountId == "acct-a" })
    }

    @Test fun `a running workflow can be cancelled and missing work is null`() = runTest {
        store.insertExecution(WorkflowExecution("w1", "acct-a", "e0", "r1", state = WorkflowState.RUNNING, idempotencyKey = "w1"))
        assertEquals(WorkflowState.CANCELLED, engine.cancelExecution("acct-a", "w1", now)?.state)
        assertNull(engine.cancelExecution("acct-a", "missing", now))
    }
}
