package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationRuleValidatorTest {
    private val now = 1_000_000L
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)

    @Test
    fun `valid rules pass while unsafe or unbounded definitions fail`() {
        assertThat(AutomationRuleValidator.validate(rule)).isEmpty()
        var deep: RuleCondition = RuleCondition.CategoryIs("X")
        repeat(6) { deep = RuleCondition.Not(deep) }
        assertThat(AutomationRuleValidator.validate(rule.copy(conditions = listOf(deep)))).isNotEmpty()
        assertThat(AutomationRuleValidator.validate(rule.copy(actions = listOf(RuleAction.CreateReminder(listOf(7, 7), 24))))).isNotEmpty()
        assertThat(AutomationRuleValidator.validate(rule.copy(actions = emptyList()))).isNotEmpty()
        assertThat(AutomationRuleValidator.validate(rule.copy(execution = RuleExecution(timezone = "Mars/Base")))).isNotEmpty()
        assertThatThrownBy { AutomationRuleValidator.requireValid(rule.copy(actions = emptyList())) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { AutomationTemplates.build("UNKNOWN", "acct-a", now) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
