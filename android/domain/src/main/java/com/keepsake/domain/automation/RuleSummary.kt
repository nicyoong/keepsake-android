package com.keepsake.domain.automation

/** Creates a plain language explanation of a validated rule. */
object RuleSummary {
    fun summary(rule: AutomationRule): String {
        val whenText = rule.trigger.name.lowercase().replace('_', ' ')
        val conditionText = if (rule.conditions.isEmpty()) "any document" else rule.conditions.joinToString(" and ") { describe(it) }
        val actionText = rule.actions.joinToString("; ") { describe(it) }
        return "When $whenText and $conditionText, then $actionText."
    }

    fun conditionText(condition: RuleCondition): String = describe(condition)

    private fun describe(condition: RuleCondition): String = when (condition) {
        is RuleCondition.CategoryIs -> "category is ${condition.category}"
        is RuleCondition.FieldTypeIs -> "field ${condition.fieldName} ${if (condition.confirmedOnly) "is confirmed" else "exists"}"
        is RuleCondition.DateWithinDays -> "date ${condition.fieldName} is within ${condition.minDays} to ${condition.maxDays} days"
        is RuleCondition.EntityMatches -> "entity ${condition.entityId} is linked"
        is RuleCondition.DocumentStatusIs -> "status is ${condition.status}"
        is RuleCondition.PropertyEquals -> "${condition.key} equals ${condition.value}"
        is RuleCondition.AllOf -> condition.conditions.joinToString(" and ", "(", ")") { describe(it) }
        is RuleCondition.AnyOf -> condition.conditions.joinToString(" or ", "(", ")") { describe(it) }
        is RuleCondition.Not -> "not ${describe(condition.condition)}"
    }

    private fun describe(action: RuleAction): String = when (action) {
        is RuleAction.CreateReminder -> "create a reminder on ${action.leadDays.sorted().joinToString(", ")} days before"
        is RuleAction.ScheduleNotification -> "schedule a notification on ${action.leadDays.sorted().joinToString(", ")} days before"
        is RuleAction.CreateInboxItem -> "create an inbox item called ${action.title}"
        is RuleAction.CreateFollowUpTask -> "create a follow up task called ${action.title}"
        is RuleAction.MarkForReview -> "mark for review because ${action.reason}"
        is RuleAction.UpdateWorkflowState -> "set workflow state to ${action.state}"
        is RuleAction.SendInAppNotification -> "send an in app notification called ${action.title}"
    }
}
