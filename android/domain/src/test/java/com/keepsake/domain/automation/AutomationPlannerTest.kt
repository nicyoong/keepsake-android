package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationPlannerTest {
    private val zone = ZoneId.of("UTC")
    private val now = 1_000_000L
    private val rule = BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", now)
    private val event = DomainEvent("e1", DomainEventType.EXTRACTED_FIELD_CONFIRMED, "acct-a", "document", "d1", now)
    private fun facts(date: LocalDate) = DocumentFacts(
        accountId = "acct-a", documentId = "d1", category = "INSURANCE",
        dates = mapOf("expiration_date" to date), confirmedDates = setOf("expiration_date"),
    )

    @Test
    fun `changed date cancels obsolete active reminders and creates new schedules`() {
        val oldFacts = facts(LocalDate.of(2026, 6, 15))
        val oldPlan = AutomationPlanner().plan(RuleMatch(rule, event, oldFacts, emptyList()), emptyList(), emptyList(), now, zone)
        assertEquals(3, oldPlan.createReminders.size)
        val newFacts = facts(LocalDate.of(2026, 7, 1))
        val newPlan = AutomationPlanner().plan(RuleMatch(rule, event, newFacts, emptyList()), oldPlan.createReminders, emptyList(), now, zone)
        assertEquals(3, newPlan.cancelReminders.size)
        assertEquals(3, newPlan.createReminders.size)
        assertTrue(newPlan.cancelReminders.all { it.status == ReminderStatus.CANCELLED })
        assertTrue(newPlan.createReminders.all { it.isActive })
    }

    @Test
    fun `old scheduled notifications are suppressed when a new date replaces them`() {
        val notifyRule = rule.copy(
            id = "r-notify",
            actions = listOf(RuleAction.ScheduleNotification(listOf(7), 9, "Policy review")),
        )
        val oldFacts = facts(LocalDate.of(2026, 6, 15))
        val first = AutomationPlanner().plan(RuleMatch(notifyRule, event, oldFacts, emptyList()), emptyList(), emptyList(), now, zone)
        assertEquals(1, first.createNotifications.size)
        val newPlan = AutomationPlanner().plan(
            RuleMatch(notifyRule, event, facts(LocalDate.of(2026, 7, 1)), emptyList()),
            first.createReminders, first.createNotifications, now, zone,
        )
        assertEquals(NotificationStatus.SUPPRESSED, newPlan.suppressNotifications.single().status)
        assertEquals(1, newPlan.createNotifications.size)
    }
}
