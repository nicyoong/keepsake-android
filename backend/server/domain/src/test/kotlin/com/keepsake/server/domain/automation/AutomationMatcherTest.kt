package com.keepsake.server.domain.automation

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationMatcherTest {
    private val now = 1_000_000L
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)
    private val facts = DocumentFacts("acct-a", "d1", "INSURANCE", "ACTIVE", setOf("expiration_date"), setOf("expiration_date"), mapOf("expiration_date" to LocalDate.of(2026, 6, 15)), setOf("expiration_date"))
    private val event = DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now, payload = mapOf("fieldId" to "f1", "fieldName" to "expiration_date"))

    @Test fun `matching enforces owner trigger confirmation and boolean conditions`() {
        val today = LocalDate.of(2026, 6, 1)
        assertThat(AutomationMatcher.matches(event, facts, listOf(rule), today)).hasSize(1)
        assertThat(AutomationMatcher.matches(event, facts, listOf(rule.copy(enabled = false)), today)).isEmpty()
        assertThat(AutomationMatcher.matches(event.copy(accountId = "acct-b"), facts, listOf(rule), today)).isEmpty()
        assertThat(AutomationMatcher.matches(event, facts.copy(confirmedDates = emptySet(), confirmedFieldTypes = emptySet()), listOf(rule), today)).isEmpty()
        val dateRule = rule.copy(conditions = listOf(RuleCondition.DateWithinDays("expiration_date", 0, 30)))
        assertThat(AutomationMatcher.matches(event, facts, listOf(dateRule), today)).hasSize(1)
        assertThat(AutomationMatcher.matches(event, facts, listOf(dateRule.copy(conditions = listOf(RuleCondition.DateWithinDays("expiration_date", 20, 30)))), today)).isEmpty()
    }

    @Test fun `facts from event stay small and confirm only field events`() {
        val confirmed = factsFromEvent(event.copy(payload = mapOf("fieldName" to "expiration_date", "date" to "2026-06-15", "category" to "INSURANCE")), "d1")
        assertThat(confirmed?.confirmedDates).containsExactly("expiration_date")
        assertThat(factsFromEvent(event.copy(type = EventType.DOCUMENT_IMPORTED, payload = mapOf("fieldName" to "expiration_date", "date" to "2026-06-15")), "d1")?.confirmedDates).isEmpty()
        assertThat(factsFromEvent(event, "d1")).isNull()
    }
}
