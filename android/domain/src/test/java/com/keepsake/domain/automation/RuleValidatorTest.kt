package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleValidatorTest {
    private val base = AutomationRule(
        id = "r1", accountId = "acct-a", name = "Invoice review", trigger = RuleTrigger.FIELD_CONFIRMED,
        conditions = listOf(RuleCondition.CategoryIs("INVOICE")),
        actions = listOf(RuleAction.CreateReminder(leadDays = listOf(7, 1), hour = 9)), createdAt = 1_000L,
    )

    @Test
    fun `nested conditions and rule settings are bounded`() {
        var deep: RuleCondition = RuleCondition.CategoryIs("INVOICE")
        repeat(6) { deep = RuleCondition.Not(deep) }
        assertTrue(RuleValidator.validate(base.copy(conditions = listOf(deep))).isNotEmpty())
        assertTrue(RuleValidator.validate(base.copy(conditions = listOf(RuleCondition.AllOf(emptyList())))).isNotEmpty())
        assertTrue(RuleValidator.validate(base.copy(actions = emptyList())).isNotEmpty())
        assertTrue(RuleValidator.validate(base.copy(execution = RuleExecutionConfig(timezone = "Mars/Base"))).isNotEmpty())
        assertEquals(emptyList<String>(), RuleValidator.validate(base))
        RuleValidator.requireValid(base)
        assertThrows(IllegalArgumentException::class.java) { RuleValidator.requireValid(base.copy(actions = emptyList())) }
    }
}
