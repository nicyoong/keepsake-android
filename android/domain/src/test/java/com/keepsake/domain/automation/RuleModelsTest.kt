package com.keepsake.domain.automation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleModelsTest {
    private val rule = AutomationRule(
        id = "r1", accountId = "acct-a", name = "Insurance", trigger = RuleTrigger.FIELD_CONFIRMED,
        conditions = listOf(RuleCondition.FieldTypeIs("expiration_date")),
        actions = listOf(RuleAction.CreateReminder()), createdAt = 1_000L,
    )

    @Test
    fun `typed rules serialize for durable storage`() {
        val encoded = Json.encodeToString(rule)
        val decoded = Json.decodeFromString<AutomationRule>(encoded)
        assertEquals(rule, decoded)
        assertTrue(encoded.contains("CreateReminder"))
    }

    @Test
    fun `rule identity time and version are validated`() {
        assertThrows(IllegalArgumentException::class.java) { rule.copy(id = "") }
        assertThrows(IllegalArgumentException::class.java) { rule.copy(updatedAt = 500L) }
        assertThrows(IllegalArgumentException::class.java) { rule.copy(version = 0) }
    }
}
