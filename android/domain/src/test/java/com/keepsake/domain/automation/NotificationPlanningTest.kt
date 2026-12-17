package com.keepsake.domain.automation
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPlanningTest {
    private val zone = ZoneId.of("UTC")
    private val now = 1_000_000L
    private val date = LocalDate.of(2026, 6, 15)
    private val facts = DocumentFacts(accountId = "acct-a", documentId = "d1", dates = mapOf("expiration_date" to date), confirmedDates = setOf("expiration_date"))
    private val event = DomainEvent("e1", DomainEventType.EXTRACTED_FIELD_CONFIRMED, "acct-a", "document", "d1", now)

    @Test
    fun `scheduled notifications and inbox items use stable ids and skip duplicates`() {
        val rule = AutomationRule(
            "r1", "acct-a", "Review", trigger = RuleTrigger.FIELD_CONFIRMED, conditions = listOf(RuleCondition.FieldTypeIs("expiration_date", true)),
            actions = listOf(
                RuleAction.ScheduleNotification(listOf(7), 9, "Policy review"), RuleAction.CreateInboxItem("Check policy", "Open document"),
                RuleAction.SendInAppNotification("Policy reminder"), RuleAction.MarkForReview("Confirm dates"),
            ), createdAt = now,
        )
        val match = RuleMatch(rule, event, facts, emptyList())
        val plan = planNotifications(match, "expiration_date" to date, emptySet(), now, zone)
        assertEquals(4, plan.creates.size)
        assertEquals(NotificationStatus.SCHEDULED, plan.creates.first().status)
        assertEquals(NotificationStatus.DELIVERED, plan.creates[1].status)
        assertTrue(plan.creates.any { it.category == "REVIEW" })
        val repeat = planNotifications(match, "expiration_date" to date, plan.ids, now, zone)
        assertTrue(repeat.creates.isEmpty()); assertFalse(repeat.ids.isEmpty())
    }

    @Test
    fun `scheduled notification without confirmed date requires review`() {
        val rule = AutomationRule(
            "r2", "acct-a", "Notify", trigger = RuleTrigger.FIELD_CONFIRMED, conditions = listOf(RuleCondition.CategoryIs("INSURANCE")),
            actions = listOf(RuleAction.ScheduleNotification(listOf(1), 9)), createdAt = now,
        )
        val plan = planNotifications(RuleMatch(rule, event, facts, emptyList()), null, emptySet(), now, zone)
        assertTrue(plan.requiresReview); assertTrue(plan.creates.isEmpty())
    }
}
