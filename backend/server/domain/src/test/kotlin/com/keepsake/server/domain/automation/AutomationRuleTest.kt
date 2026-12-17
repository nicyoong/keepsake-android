package com.keepsake.server.domain.automation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationRuleTest {
    private val now = 1_000_000L
    private val rule = AutomationTemplates.build("INSURANCE_EXPIRATION", "acct-a", now)

    @Test
    fun `typed rules serialize for storage`() {
        val decoded = Json.decodeFromString<AutomationRule>(Json.encodeToString(rule))
        assertThat(decoded).isEqualTo(rule)
        assertThat(decoded.actions.single()).isInstanceOf(RuleAction.CreateReminder::class.java)
        assertThatThrownBy { rule.copy(id = "") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { rule.copy(updatedAt = 500L) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
