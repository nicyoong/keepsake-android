package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.ZoneId

internal data class ReminderPlanning(
    val creates: List<AutomationReminder>, val ids: Set<String>,
    val audits: List<String>, val requiresReview: Boolean,
)

internal fun planReminders(
    match: RuleMatch, dateField: Pair<String, LocalDate>?,
    existingIds: Set<String>, now: Long, accountZone: ZoneId,
): ReminderPlanning {
    val rule = match.rule
    val facts = match.facts
    val zone = rule.execution.timezone ?: accountZone.id
    val creates = mutableListOf<AutomationReminder>()
    val ids = mutableSetOf<String>()
    val audits = mutableListOf<String>()
    var review = false
    rule.actions.forEach { action ->
        when (action) {
            is RuleAction.CreateReminder -> {
                val triggers = scheduleTriggers(dateField, facts, action.leadDays, action.hour, zone, now)
                if (triggers == null) {
                    review = true; audits += "No confirmed date field for rule ${rule.id}"
                } else triggers.forEach { trigger ->
                    val id = "rem:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                    ids += id
                    if (id !in existingIds) creates += reminderRecord(facts, rule, id, trigger, action.title, action.priority, now)
                }
            }
            is RuleAction.CreateFollowUpTask -> {
                val triggers = scheduleTriggers(dateField, facts, listOf(action.leadDays), 9, zone, now)
                if (triggers == null) {
                    review = true; audits += "No confirmed date field for follow up task ${action.title}"
                } else triggers.forEach { trigger ->
                    val id = "task:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                    ids += id
                    if (id !in existingIds) creates += reminderRecord(facts, rule, id, trigger, action.title, ReminderPriority.NORMAL, now)
                }
            }
            is RuleAction.UpdateWorkflowState -> audits += "Workflow state note: ${action.state}"
            else -> Unit
        }
    }
    return ReminderPlanning(creates, ids, audits, review)
}
