package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationTemplatesTest {
    @Test
    fun `templates map confirmed fields to safe reminders and review actions`() {
        listOf("INSURANCE_EXPIRATION", "WARRANTY_EXPIRATION", "CONTRACT_RENEWAL", "CONTRACT_CANCELLATION", "INVOICE_DUE").forEach { name ->
            val rule = AutomationTemplates.build(name, "acct-a", 1_000L)
            assertThat(rule.enabled).isTrue()
            assertThat(rule.actions.single()).isInstanceOf(RuleAction.CreateReminder::class.java)
            assertThat(AutomationRuleValidator.validate(rule)).isEmpty()
        }
        val missing = AutomationTemplates.build("MISSING_EXPIRATION", "acct-a", 1_000L)
        assertThat(missing.actions.single()).isInstanceOf(RuleAction.MarkForReview::class.java)
        val invoice = AutomationTemplates.build("INVOICE_DUE", "acct-a", 1_000L)
        assertThat((invoice.actions.single() as RuleAction.CreateReminder).leadDays).containsExactly(7, 1, 0)
    }
}
