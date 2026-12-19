package com.keepsake.domain.automation

import java.time.ZoneId

/** Validates typed rule definitions before storage or execution. */
object RuleValidator {

    fun validate(rule: AutomationRule): List<String> = buildList {
        if (rule.id.isBlank() || rule.id.length > 120) add("Rule id is invalid")
        if (rule.accountId.isBlank()) add("Rule owner is required")
        if (rule.name.isBlank() || rule.name.length > 120) add("Rule name must be 1 to 120 characters")
        if (rule.description.length > 1000) add("Rule description is too long")
        if (rule.conditions.size > RuleConditionValidator.MAX_NODES) add("Too many rule conditions")
        rule.conditions.forEach { RuleConditionValidator.validate(it, 1, this) }
        if (rule.actions.isEmpty() || rule.actions.size > RuleActionValidator.MAX_ACTIONS) {
            add("Rule needs 1 to ${RuleActionValidator.MAX_ACTIONS} actions")
        }
        rule.actions.forEach { RuleActionValidator.validate(it, this) }
        if (rule.execution.maxAttempts !in 1..10) add("Max attempts must be between 1 and 10")
        if (rule.execution.maxReminders !in 1..20) add("Max reminders must be between 1 and 20")
        val zone = rule.execution.timezone
        if (zone != null && runCatching { ZoneId.of(zone) }.isFailure) add("Timezone is not valid")
    }

    fun requireValid(rule: AutomationRule) {
        val errors = validate(rule)
        require(errors.isEmpty()) { errors.joinToString("; ") }
    }
}
