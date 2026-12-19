package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInAutomationTemplatesTest {
    @Test
    fun `built in templates use confirmed dates and safe reminder actions`() {
        val insurance = BuiltInAutomationTemplates.build(AutomationTemplate.INSURANCE_EXPIRATION, "acct-a", "r-ins", 1_000L)
        assertEquals(RuleTrigger.FIELD_CONFIRMED, insurance.trigger)
        assertTrue(insurance.conditions.contains(RuleCondition.FieldTypeIs("expiration_date", true)))
        val action = insurance.actions.single() as RuleAction.CreateReminder
        assertEquals(listOf(30, 7, 1), action.leadDays)
        assertEquals(ReminderPriority.HIGH, action.priority)
        assertTrue(RuleValidator.validate(insurance).isEmpty())
        val warranty = BuiltInAutomationTemplates.build(AutomationTemplate.WARRANTY_EXPIRATION, "acct-a", "r-war", 1_000L)
        assertTrue(warranty.conditions.contains(RuleCondition.FieldTypeIs("coverage_end", true)))
        val contract = BuiltInAutomationTemplates.build(AutomationTemplate.CONTRACT_RENEWAL, "acct-a", "r-con", 1_000L)
        assertTrue(contract.conditions.contains(RuleCondition.FieldTypeIs("renewal_date", true)))
        assertFalse(contract.description.contains("automatic renewal"))
    }

    @Test
    fun `invoice and missing expiration templates stay deterministic`() {
        val invoice = BuiltInAutomationTemplates.build(AutomationTemplate.INVOICE_DUE, "acct-a", "r-inv", 1_000L)
        assertEquals(listOf(7, 1, 0), (invoice.actions.single() as RuleAction.CreateReminder).leadDays)
        assertTrue(invoice.actions.none { it.toString().contains("Paid", ignoreCase = true) })
        val missing = BuiltInAutomationTemplates.build(AutomationTemplate.MISSING_EXPIRATION, "acct-a", "r-miss", 1_000L)
        assertEquals(RuleTrigger.DOCUMENT_UPDATED, missing.trigger)
        assertTrue(missing.actions.single() is RuleAction.MarkForReview)
        assertTrue(RuleSummary.summary(missing).contains("mark for review"))
        val cancellation = BuiltInAutomationTemplates.build(AutomationTemplate.CONTRACT_CANCELLATION, "acct-a", "r-can", 1_000L)
        assertTrue(cancellation.conditions.contains(RuleCondition.FieldTypeIs("cancellation_deadline", true)))
    }
}
