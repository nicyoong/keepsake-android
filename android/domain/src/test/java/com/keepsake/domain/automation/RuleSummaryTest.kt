package com.keepsake.domain.automation

import org.junit.Assert.assertTrue
import org.junit.Test

class RuleSummaryTest {
    @Test
    fun `summary explains triggers boolean conditions and actions`() {
        val rule = AutomationRule(
            "r1", "acct-a", "Review", trigger = RuleTrigger.FIELD_CONFIRMED,
            conditions = listOf(
                RuleCondition.AnyOf(listOf(RuleCondition.CategoryIs("INVOICE"), RuleCondition.DocumentStatusIs("ACTIVE"))),
                RuleCondition.Not(RuleCondition.FieldTypeIs("due_date", true)),
            ),
            actions = listOf(
                RuleAction.CreateReminder(listOf(7, 1), 9, "Invoice"),
                RuleAction.MarkForReview("Check invoice"),
            ), createdAt = 1_000L,
        )
        val summary = RuleSummary.summary(rule)
        assertTrue(summary.startsWith("When field confirmed"))
        assertTrue(summary.contains("category is INVOICE or status is ACTIVE"))
        assertTrue(summary.contains("not field due_date is confirmed"))
        assertTrue(summary.contains("create a reminder on 1, 7 days before"))
        assertTrue(summary.contains("mark for review because Check invoice"))
    }
}
