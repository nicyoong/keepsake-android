package com.keepsake.domain.automation

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeAutomationStoreTest {
    @Test
    fun `fake store enforces duplicate event ids and account scoping`() = runTest {
        val store = FakeAutomationStore()
        val event = DomainEvent("e1", DomainEventType.DOCUMENT_IMPORTED, "acct-a", "document", "d1", 1_000L)
        assertTrue(store.enqueueEvent(event))
        assertFalse(store.enqueueEvent(event))
        store.saveRule(AutomationRule("r1", "acct-a", "Rule", trigger = RuleTrigger.DOCUMENT_IMPORTED, conditions = emptyList(), actions = listOf(RuleAction.MarkForReview("x")), createdAt = 1L))
        assertTrue(store.rules("acct-a").size == 1)
        assertTrue(store.rules("acct-b").isEmpty())
    }
}
