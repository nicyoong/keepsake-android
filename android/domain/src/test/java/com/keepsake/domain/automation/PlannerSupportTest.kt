package com.keepsake.domain.automation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlannerSupportTest {
    private val date = LocalDate.of(2026, 6, 15)
    private val rule = BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r1", 1_000L)
    private val facts = DocumentFacts(
        accountId = "acct-a", documentId = "d1", category = "INSURANCE",
        dates = mapOf("expiration_date" to date), confirmedDates = setOf("expiration_date"),
    )
    private val event = DomainEvent("e1", DomainEventType.EXTRACTED_FIELD_CONFIRMED, "acct-a", "document", "d1", 1_000L)

    @Test
    fun `confirmed dates require both a stored date and user confirmation`() {
        val match = RuleMatch(rule, event, facts, emptyList())
        assertEquals("expiration_date" to date, match.confirmedDateField())
        assertNull(RuleMatch(rule, event, facts.copy(confirmedDates = emptySet()), emptyList()).confirmedDateField())
        assertNull(scheduleTriggers(null, facts, listOf(30), 9, "UTC", 0L))
        assertNull(scheduleTriggers("expiration_date" to date, facts.copy(dates = emptyMap()), listOf(30), 9, "UTC", 0L))
    }

    @Test
    fun `planning records keep references and privacy safe text`() {
        val trigger = scheduleTriggers("expiration_date" to date, facts, listOf(30), 9, "UTC", 0L)!!.single()
        val reminder = reminderRecord(facts, rule, "rem:1", trigger, "Insurance", ReminderPriority.HIGH, 10L)
        assertEquals("d1", reminder.documentId)
        assertEquals("2026-05-16", reminder.dueDate)
        val scheduled = scheduledNotificationRecord(facts, rule, "ntf:1", trigger, "Renewal", 10L)
        assertEquals(NotificationStatus.SCHEDULED, scheduled.status)
        val immediate = immediateNotificationRecord(facts, "inbox:1", "Review", "Open Keepsake", "REVIEW", NotificationPriority.HIGH, 10L)
        assertEquals(NotificationStatus.DELIVERED, immediate.status)
        assertEquals("d1", immediate.deepLinkId)
    }
}
