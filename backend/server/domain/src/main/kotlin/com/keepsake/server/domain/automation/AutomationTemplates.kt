package com.keepsake.server.domain.automation

/** Deterministic built in rules that require confirmed document fields. */
object AutomationTemplates {
    fun build(template: String, accountId: String, now: Long): AutomationRule {
        val slug = template.uppercase()
        return when (slug) {
            "INSURANCE_EXPIRATION" -> rule(accountId, "Insurance expiration", RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.CategoryIs("INSURANCE"), RuleCondition.FieldTypeIs("expiration_date")), RuleAction.CreateReminder(listOf(30, 7, 1), 9, "Insurance expiration"), now)
            "WARRANTY_EXPIRATION" -> rule(accountId, "Warranty expiration", RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.FieldTypeIs("coverage_end")), RuleAction.CreateReminder(listOf(30, 7, 1), 9, "Warranty coverage ending"), now)
            "CONTRACT_RENEWAL" -> rule(accountId, "Contract renewal review", RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.CategoryIs("CONTRACT"), RuleCondition.FieldTypeIs("renewal_date")), RuleAction.CreateReminder(listOf(30, 14, 7), 9, "Contract renewal review"), now)
            "CONTRACT_CANCELLATION" -> rule(accountId, "Contract cancellation deadline", RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.CategoryIs("CONTRACT"), RuleCondition.FieldTypeIs("cancellation_deadline")), RuleAction.CreateReminder(listOf(14, 3, 0), 9, "Contract cancellation deadline"), now)
            "INVOICE_DUE" -> rule(accountId, "Invoice payment reminder", RuleTrigger.FIELD_CONFIRMED, listOf(RuleCondition.CategoryIs("INVOICE"), RuleCondition.FieldTypeIs("due_date")), RuleAction.CreateReminder(listOf(7, 1, 0), 9, "Invoice payment due"), now)
            "MISSING_EXPIRATION" -> rule(accountId, "Flag missing expiration", RuleTrigger.DOCUMENT_UPDATED, listOf(RuleCondition.CategoryIs("INSURANCE"), RuleCondition.Not(RuleCondition.FieldTypeIs("expiration_date", false))), RuleAction.MarkForReview("Missing expiration date"), now)
            else -> throw IllegalArgumentException("Unknown automation template")
        }
    }

    private fun rule(accountId: String, name: String, trigger: RuleTrigger, conditions: List<RuleCondition>, action: RuleAction, now: Long) =
        AutomationRule(id = "tpl:" + name.lowercase().replace(' ', '-'), accountId = accountId, name = name, description = "Built in automation: $name", trigger = trigger, conditions = conditions, actions = listOf(action), createdAt = now)
}
