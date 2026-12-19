package com.keepsake.server.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
class AutomationPlannerTest {
    private val now = 1_000_000L; private val zone = ZoneId.of("UTC")
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)
    private val event = DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now)
    private fun facts(date: LocalDate) = DocumentFacts("acct-a", "d1", "INSURANCE", dates = mapOf("expiration_date" to date), confirmedDates = setOf("expiration_date"))
    @Test fun `confirmed date creates reminders and changed date cancels obsolete schedules`() {
        val planner = AutomationPlanner()
        val first = planner.plan(RuleMatch(rule, event, facts(LocalDate.of(2026, 6, 15))), emptyList(), emptyList(), now, zone)
        assertThat(first.createReminders.map { it.dueDate }).containsExactly("2026-05-16", "2026-06-08", "2026-06-14"); assertThat(first.requiresReview).isFalse()
        val second = planner.plan(RuleMatch(rule, event, facts(LocalDate.of(2026, 7, 1))), first.createReminders, emptyList(), now, zone)
        assertThat(second.cancelReminders).hasSize(3); assertThat(second.createReminders).hasSize(3)
        assertThat(second.cancelReminders).allMatch { it.status == ReminderStatus.CANCELLED }
    }
    @Test fun `notifications skip duplicates and obsolete schedules are suppressed`() {
        val notifyRule = rule.copy(id = "r-notify", actions = listOf(RuleAction.ScheduleNotification(listOf(7), 9, "Policy"), RuleAction.MarkForReview("Check policy")))
        val planner = AutomationPlanner()
        val first = planner.plan(RuleMatch(notifyRule, event, facts(LocalDate.of(2026, 6, 15))), emptyList(), emptyList(), now, zone)
        assertThat(first.createNotifications).hasSize(2); assertThat(planner.plan(RuleMatch(notifyRule, event, facts(LocalDate.of(2026, 6, 15))), emptyList(), first.createNotifications, now, zone).createNotifications).isEmpty()
        val moved = planner.plan(RuleMatch(notifyRule, event, facts(LocalDate.of(2026, 7, 1))), emptyList(), first.createNotifications, now, zone)
        assertThat(moved.suppressNotifications.single().status).isEqualTo(NotificationStatus.SUPPRESSED)
    }
}
