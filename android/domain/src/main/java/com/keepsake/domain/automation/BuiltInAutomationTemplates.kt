package com.keepsake.domain.automation

enum class AutomationTemplate {
    INSURANCE_EXPIRATION, WARRANTY_EXPIRATION, CONTRACT_RENEWAL,
    CONTRACT_CANCELLATION, INVOICE_DUE, MISSING_EXPIRATION,
}

/** Deterministic built in rules. They require confirmed fields before scheduling reminders. */
object BuiltInAutomationTemplates {
    fun build(template: AutomationTemplate, accountId: String, ruleId: String, now: Long, enabled: Boolean = true): AutomationRule =
        when (template) {
            AutomationTemplate.INSURANCE_EXPIRATION -> rule(
                accountId, ruleId, "Insurance expiration", "Remind me before my insurance expires", enabled,
                RuleTrigger.FIELD_CONFIRMED,
                listOf(RuleCondition.CategoryIs("INSURANCE"), RuleCondition.FieldTypeIs("expiration_date", true)),
                RuleAction.CreateReminder(listOf(30, 7, 1), 9, "Insurance expiration", ReminderPriority.HIGH), now,
            )
            AutomationTemplate.WARRANTY_EXPIRATION -> rule(
                accountId, ruleId, "Warranty expiration", "Remind me before my warranty expires", enabled,
                RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.FieldTypeIs("coverage_end", true)),
                RuleAction.CreateReminder(listOf(30, 7, 1), 9, "Warranty coverage ending", ReminderPriority.NORMAL), now,
            )
            AutomationTemplate.CONTRACT_RENEWAL -> rule(
                accountId, ruleId, "Contract renewal review", "Track a contract renewal date", enabled,
                RuleTrigger.FIELD_CONFIRMED,
                listOf(RuleCondition.CategoryIs("CONTRACT"), RuleCondition.FieldTypeIs("renewal_date", true)),
                RuleAction.CreateReminder(listOf(30, 14, 7), 9, "Contract renewal review", ReminderPriority.HIGH), now,
            )
            AutomationTemplate.CONTRACT_CANCELLATION -> rule(
                accountId, ruleId, "Contract cancellation deadline", "Track a contract cancellation deadline", enabled,
                RuleTrigger.FIELD_CONFIRMED,
                listOf(RuleCondition.CategoryIs("CONTRACT"), RuleCondition.FieldTypeIs("cancellation_deadline", true)),
                RuleAction.CreateReminder(listOf(14, 3, 0), 9, "Contract cancellation deadline", ReminderPriority.URGENT), now,
            )
            AutomationTemplate.INVOICE_DUE -> rule(
                accountId, ruleId, "Invoice payment reminder", "Remind me when an invoice is due", enabled,
                RuleTrigger.FIELD_CONFIRMED,
                listOf(RuleCondition.CategoryIs("INVOICE"), RuleCondition.FieldTypeIs("due_date", true)),
                RuleAction.CreateReminder(listOf(7, 1, 0), 9, "Invoice payment due", ReminderPriority.HIGH), now,
            )
            AutomationTemplate.MISSING_EXPIRATION -> rule(
                accountId, ruleId, "Flag missing expiration", "Flag insurance documents with no expiration date", enabled,
                RuleTrigger.DOCUMENT_UPDATED,
                listOf(RuleCondition.CategoryIs("INSURANCE"), RuleCondition.Not(RuleCondition.FieldTypeIs("expiration_date", false))),
                RuleAction.MarkForReview("Missing expiration date"), now,
            )
        }

    private fun rule(
        accountId: String, ruleId: String, name: String, description: String, enabled: Boolean,
        trigger: RuleTrigger, conditions: List<RuleCondition>, action: RuleAction, now: Long,
    ) = AutomationRule(
        id = ruleId, accountId = accountId, name = name, description = description, enabled = enabled,
        trigger = trigger, conditions = conditions, actions = listOf(action), createdAt = now, updatedAt = now,
    )
}
