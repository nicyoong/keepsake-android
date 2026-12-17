package com.keepsake.domain.automation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEngineTest {
    private val engine = RuleEngine()
    private val today = LocalDate.of(2026, 1, 1)
    private val rule = AutomationRule(
        id = "r1", accountId = "acct-a", name = "Insurance", trigger = RuleTrigger.FIELD_CONFIRMED,
        conditions = listOf(RuleCondition.CategoryIs("INSURANCE")),
        actions = listOf(RuleAction.MarkForReview("Review coverage")), createdAt = 1_000L,
    )
    private val facts = DocumentFacts(
        accountId = "acct-a", documentId = "d1", category = "INSURANCE",
        fieldTypes = setOf("expiration_date"), confirmedFieldTypes = setOf("expiration_date"),
    )
    private val event = DomainEvent(
        id = "e1", type = DomainEventType.EXTRACTED_FIELD_CONFIRMED, accountId = "acct-a",
        aggregateType = "document", aggregateId = "d1", occurredAt = 1_000L,
    )

    @Test
    fun `a matching enabled rule returns its passed conditions`() {
        val match = engine.matches(event, facts, listOf(rule), today).single()
        assertEquals("r1", match.rule.id)
        assertEquals(listOf("category is INSURANCE"), match.passedConditions)
    }

    @Test
    fun `disabled rules wrong triggers and other accounts do not match`() {
        assertTrue(engine.matches(event, facts, listOf(rule.copy(enabled = false)), today).isEmpty())
        assertTrue(engine.matches(event.copy(type = DomainEventType.DOCUMENT_IMPORTED), facts, listOf(rule), today).isEmpty())
        assertTrue(engine.matches(event.copy(accountId = "acct-b"), facts, listOf(rule), today).isEmpty())
        assertTrue(engine.matches(event.copy(aggregateId = "d2"), facts, listOf(rule), today).isEmpty())
        assertTrue(engine.matches(event, facts, listOf(rule.copy(accountId = "acct-b")), today).isEmpty())
    }
}
