package com.keepsake.server.domain.automation

import java.time.LocalDate
import java.time.ZoneId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationPlanningSupportTest {
    private val now = 1_000_000L
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)
    private val facts = DocumentFacts("acct-a", "d1", "INSURANCE", dates = mapOf("expiration_date" to LocalDate.of(2026, 6, 15)), confirmedDates = setOf("expiration_date"))
    private val event = DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now)

    @Test
    fun `confirmed date field requires stored date and user confirmation`() {
        val match = RuleMatch(rule, event, facts)
        assertThat(match.confirmedDateField()).isEqualTo("expiration_date" to LocalDate.of(2026, 6, 15))
        assertThat(RuleMatch(rule, event, facts.copy(confirmedDates = emptySet())).confirmedDateField()).isNull()
        assertThat(triggersFor(null, facts, listOf(30), 9, "UTC", 0)).isNull()
        assertThat(triggersFor("expiration_date" to LocalDate.of(2026, 6, 15), facts.copy(dates = emptyMap()), listOf(30), 9, "UTC", 0)).isNull()
        assertThat(defaultZone(rule, ZoneId.of("America/New_York"))).isEqualTo("America/New_York")
        assertThat(defaultZone(rule.copy(execution = RuleExecution(timezone = "UTC")), ZoneId.of("America/New_York"))).isEqualTo("UTC")
    }

    @Test
    fun `reminder and notification records keep references and states separate`() {
        val trigger = triggersFor("expiration_date" to LocalDate.of(2026, 6, 15), facts, listOf(30), 9, "UTC", 0)!!.single()
        val reminder = reminderFor(facts, rule, "rem:1", trigger, "Insurance", now)
        assertThat(reminder.documentId).isEqualTo("d1")
        assertThat(reminder.status).isEqualTo(ReminderStatus.UPCOMING)
        val immediate = notificationFor(facts, "inbox:1", "Review", "Open document", "INBOX", NotificationStatus.DELIVERED, now, now)
        assertThat(immediate.deliveredAt).isEqualTo(now)
        val scheduled = notificationFor(facts, "ntf:1", "Review", "Open document", "AUTOMATION", NotificationStatus.SCHEDULED, trigger.atEpochMs, now, "ANDROID")
        assertThat(scheduled.deliveredAt).isNull()
        assertThat(scheduled.attempts).isZero()
    }
}
