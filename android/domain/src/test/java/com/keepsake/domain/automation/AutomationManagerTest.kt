package com.keepsake.domain.automation

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AutomationManagerTest {
    private val store = FakeAutomationStore(); private var now = 10_000L
    private val manager = AutomationManager(store, { now })
    private val rule = BuiltInAutomationTemplates.build(AutomationTemplate.INVOICE_DUE, "acct-a", "r1", 1_000L)

    @Test fun `rules are validated enabled and deleted only by their owner`() = runTest {
        assertTrue(manager.saveRule("acct-a", rule)); assertFalse(manager.saveRule("acct-b", rule))
        assertFalse(manager.saveRule("acct-a", rule.copy(actions = emptyList())))
        assertNull(manager.setRuleEnabled("acct-b", "r1", false))
        assertEquals(false, manager.setRuleEnabled("acct-a", "r1", false)?.enabled)
        assertFalse(manager.deleteRule("acct-b", "r1")); assertTrue(manager.deleteRule("acct-a", "r1"))
    }

    @Test fun `reminder and notification actions enforce ownership`() = runTest {
        store.saveReminder(AutomationReminder("rem1", "acct-a", "Policy", dueAt = 5_000L, createdAt = 1_000L))
        assertNull(manager.completeReminder("acct-b", "rem1"))
        assertEquals(20_000L, manager.snoozeReminder("acct-a", "rem1", 20_000L)?.dueAt)
        assertEquals(ReminderStatus.COMPLETED, manager.completeReminder("acct-a", "rem1")?.status)
        now = 25_000L; assertEquals(ReminderStatus.OVERDUE, manager.reopenReminder("acct-a", "rem1")?.status)
        store.saveNotification(AutomationNotification("n1", "acct-a", "Invoice", "Body", "INVOICE", dedupeKey = "n1", createdAt = 1L, scheduledAt = 2L, status = NotificationStatus.DELIVERED))
        assertNull(manager.markNotificationRead("acct-b", "n1"))
        assertEquals(NotificationStatus.READ, manager.markNotificationRead("acct-a", "n1")?.status)
        assertEquals(NotificationStatus.DISMISSED, manager.dismissNotification("acct-a", "n1")?.status)
    }

    @Test fun `suggestion approval creates one rule`() = runTest {
        val suggestion = AutomationSuggestionEngine.suggest("acct-a", "d1", "INVOICE", listOf(SuggestionEvidence("d1", "f1", "due_date", "2026-06-01", true, false)), emptyList(), 1_000L).single()
        store.saveSuggestion(suggestion); assertNull(manager.approveSuggestion("acct-b", suggestion.id))
        val created = manager.approveSuggestion("acct-a", suggestion.id)
        assertEquals(listOf(7, 1, 0), (created?.actions?.single() as RuleAction.CreateReminder).leadDays)
        assertEquals(SuggestionStatus.APPROVED, store.suggestion("acct-a", suggestion.id)?.status)
        assertNull(manager.approveSuggestion("acct-a", suggestion.id))
    }
}
