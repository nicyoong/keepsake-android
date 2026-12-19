package com.keepsake.domain.automation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEvaluatorTest {
    private val evaluator = RuleEvaluator()
    private val today = LocalDate.of(2026, 1, 1)
    private val rule = AutomationRule(
        id = "r1", accountId = "acct-a", name = "Dates", trigger = RuleTrigger.FIELD_CONFIRMED,
        conditions = emptyList(), actions = listOf(RuleAction.MarkForReview("x")), createdAt = 1_000L,
    )
    private val facts = DocumentFacts(
        accountId = "acct-a", documentId = "d1", category = "INSURANCE", documentStatus = "ACTIVE",
        fieldTypes = setOf("expiration_date", "renewal_date"),
        confirmedFieldTypes = setOf("expiration_date"),
        dates = mapOf("expiration_date" to LocalDate.of(2026, 1, 10)),
        confirmedDates = setOf("expiration_date"),
        entityIds = setOf("asset-1"), properties = mapOf("archived" to "false"),
    )

    @Test
    fun `date proximity requires a confirmed date unless the rule opts in`() {
        val within = RuleCondition.DateWithinDays("expiration_date", 0, 30)
        assertTrue(evaluator.evaluate(within, rule, facts, today))
        assertFalse(evaluator.evaluate(RuleCondition.DateWithinDays("expiration_date", 20, 30), rule, facts, today))
        assertFalse(evaluator.evaluate(within, rule, facts.copy(confirmedDates = emptySet()), today))
        assertTrue(evaluator.evaluate(within, rule.copy(execution = RuleExecutionConfig(allowUncertain = true)), facts.copy(confirmedDates = emptySet()), today))
    }

    @Test
    fun `boolean conditions combine typed facts`() {
        val condition = RuleCondition.AllOf(
            listOf(
                RuleCondition.FieldTypeIs("expiration_date", true),
                RuleCondition.AnyOf(listOf(RuleCondition.EntityMatches("asset-1"), RuleCondition.DocumentStatusIs("ARCHIVED"))),
                RuleCondition.Not(RuleCondition.PropertyEquals("archived", "true")),
            ),
        )
        assertTrue(evaluator.evaluate(condition, rule, facts, today))
        assertFalse(evaluator.evaluate(condition, rule, facts.copy(entityIds = emptySet()), today))
        assertEquals(
            "field expiration_date is confirmed",
            RuleSummary.conditionText(RuleCondition.FieldTypeIs("expiration_date", true)),
        )
    }
}
