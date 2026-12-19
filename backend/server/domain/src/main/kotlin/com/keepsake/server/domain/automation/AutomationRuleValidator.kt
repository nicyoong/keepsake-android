package com.keepsake.server.domain.automation

import java.time.ZoneId

/** Validates bounded typed rules. No user supplied executable expression is accepted. */
object AutomationRuleValidator {
    private const val MAX_DEPTH = 5
    private const val MAX_NODES = 20
    private const val MAX_ACTIONS = 10

    fun validate(rule: AutomationRule): List<String> = buildList {
        if (rule.name.length > 120) add("Rule name is too long")
        if (rule.description.length > 1000) add("Rule description is too long")
        if (rule.conditions.size > MAX_NODES) add("Too many conditions")
        rule.conditions.forEach { condition(it, 1, this) }
        if (rule.actions.isEmpty() || rule.actions.size > MAX_ACTIONS) add("Rule needs 1 to $MAX_ACTIONS actions")
        rule.actions.forEach { action(it, this) }
        if (rule.execution.maxAttempts !in 1..10) add("Max attempts must be between 1 and 10")
        rule.execution.timezone?.let { zone ->
            if (runCatching { ZoneId.of(zone) }.isFailure) add("Timezone is not valid")
        }
    }

    fun requireValid(rule: AutomationRule) {
        val errors = validate(rule)
        require(errors.isEmpty()) { errors.joinToString("; ") }
    }

    private fun condition(node: RuleCondition, depth: Int, errors: MutableList<String>) {
        if (depth > MAX_DEPTH) { errors.add("Condition nesting is too deep"); return }
        when (node) {
            is RuleCondition.CategoryIs -> if (node.category.isBlank()) errors.add("Category is required")
            is RuleCondition.FieldTypeIs -> if (node.fieldName.isBlank()) errors.add("Field name is required")
            is RuleCondition.DateWithinDays -> if (node.fieldName.isBlank() || node.minDays < 0 || node.maxDays < node.minDays || node.maxDays > 3650) {
                errors.add("Date condition is invalid")
            }
            is RuleCondition.DocumentStatusIs -> if (node.status.isBlank()) errors.add("Status is required")
            is RuleCondition.PropertyEquals -> if (node.key.isBlank() || node.value.isBlank()) errors.add("Property is incomplete")
            is RuleCondition.AllOf -> group(node.conditions, depth, errors)
            is RuleCondition.AnyOf -> group(node.conditions, depth, errors)
            is RuleCondition.Not -> condition(node.condition, depth + 1, errors)
        }
    }

    private fun group(nodes: List<RuleCondition>, depth: Int, errors: MutableList<String>) {
        if (nodes.isEmpty() || nodes.size > MAX_NODES) errors.add("Condition group is invalid")
        nodes.forEach { condition(it, depth + 1, errors) }
    }

    private fun action(node: RuleAction, errors: MutableList<String>) {
        when (node) {
            is RuleAction.CreateReminder -> offsets(node.leadDays, node.hour, node.title, errors)
            is RuleAction.ScheduleNotification -> offsets(node.leadDays, node.hour, node.title, errors)
            is RuleAction.CreateFollowUpTask -> if (node.title.isBlank() || node.leadDays !in 0..365) errors.add("Task action is invalid")
            is RuleAction.MarkForReview -> if (node.reason.isBlank() || node.reason.length > 300) errors.add("Review reason is invalid")
            is RuleAction.UpdateWorkflowState -> if (node.state.isBlank() || node.state.length > 60) errors.add("Workflow state is invalid")
            is RuleAction.CreateInboxItem -> if (node.title.isBlank() || node.title.length > 200) errors.add("Inbox title is invalid")
            is RuleAction.SendInAppNotification -> if (node.title.isBlank() || node.title.length > 200) errors.add("Notification title is invalid")
        }
    }

    private fun offsets(days: List<Int>, hour: Int, title: String?, errors: MutableList<String>) {
        if (days.isEmpty() || days.size > 8 || days.any { it !in 0..3650 } || days.distinct().size != days.size) errors.add("Offsets are invalid")
        if (hour !in 0..23) errors.add("Hour must be between 0 and 23")
        if (title != null && title.length > 300) errors.add("Reminder title is too long")
    }
}
