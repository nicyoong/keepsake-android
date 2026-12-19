package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanningTest {
    private val zone = ZoneId.of("UTC")
    private val now = 1_000_000L
    private val date = LocalDate.of(2026, 6, 15)
    private val rule = BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", now)
    private val facts = DocumentFacts(
        accountId = "acct-a", documentId = "d1", category = "INSURANCE",
        dates = mapOf("expiration_date" to date), confirmedDates = setOf("expiration_date"),
    )
    private val event = DomainEvent("e1", DomainEventType.EXTRACTED_FIELD_CONFIRMED, "acct-a", "document", "d1", now)
    private val match = RuleMatch(rule, event, facts, emptyList())

    @Test
    fun `insurance rule creates stable relative reminder ids and skips existing ones`() {
        val plan = planReminders(match, match.confirmedDateField(), emptySet(), now, zone)
        assertEquals(3, plan.creates.size)
        assertFalse(plan.requiresReview)
        val firstId = plan.creates.first().id
        val repeated = planReminders(match, match.confirmedDateField(), setOf(firstId), now, zone)
        assertEquals(2, repeated.creates.size)
        assertTrue(repeated.ids.contains(firstId))
    }

    @Test
    fun `missing confirmed date requires review and follow up actions use normal priority`() {
        val review = planReminders(match, null, emptySet(), now, zone)
        assertTrue(review.requiresReview)
        assertTrue(review.creates.isEmpty())
        val followUp = rule.copy(
            id = "r2",
            actions = listOf(RuleAction.CreateFollowUpTask("Call insurer", 3), RuleAction.UpdateWorkflowState("REVIEWED")),
        )
        val planned = planReminders(RuleMatch(followUp, event, facts, emptyList()), "expiration_date" to date, emptySet(), now, zone)
        assertEquals(ReminderPriority.NORMAL, planned.creates.single().priority)
        assertTrue(planned.audits.any { it.contains("REVIEWED") })
    }
}
