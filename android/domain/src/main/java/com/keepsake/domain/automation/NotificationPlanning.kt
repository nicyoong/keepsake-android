package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.ZoneId

internal data class NotificationPlanning(
    val creates: List<AutomationNotification>, val ids: Set<String>,
    val audits: List<String>, val requiresReview: Boolean,
)

internal fun planNotifications(
    match: RuleMatch, dateField: Pair<String, LocalDate>?,
    existingIds: Set<String>, now: Long, accountZone: ZoneId,
): NotificationPlanning {
    val rule = match.rule
    val facts = match.facts
    val zone = rule.execution.timezone ?: accountZone.id
    val creates = mutableListOf<AutomationNotification>()
    val ids = mutableSetOf<String>()
    val audits = mutableListOf<String>()
    var review = false
    rule.actions.forEachIndexed { index, action ->
        when (action) {
            is RuleAction.ScheduleNotification -> {
                val triggers = scheduleTriggers(dateField, facts, action.leadDays, action.hour, zone, now)
                if (triggers == null) {
                    review = true; audits += "No confirmed date field for notification in rule ${rule.id}"
                } else triggers.forEach { trigger ->
                    val id = "ntf:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                    ids += id
                    if (id !in existingIds) {
                        creates += scheduledNotificationRecord(facts, rule, id, trigger, action.title ?: rule.name, now)
                    }
                }
            }
            is RuleAction.CreateInboxItem -> {
                val id = "inbox:${rule.id}:${facts.documentId}:$index"
                ids += id
                if (id !in existingIds) creates += immediateNotificationRecord(facts, id, action.title, action.body ?: rule.description, "INBOX", NotificationPriority.DEFAULT, now)
            }
            is RuleAction.SendInAppNotification -> {
                val id = "inapp:${rule.id}:${facts.documentId}:$index"
                ids += id
                if (id !in existingIds) creates += immediateNotificationRecord(facts, id, action.title, action.body ?: rule.description, "IN_APP", NotificationPriority.DEFAULT, now)
            }
            is RuleAction.MarkForReview -> {
                val id = "review:${rule.id}:${facts.documentId}:$index"
                ids += id
                if (id !in existingIds) creates += immediateNotificationRecord(facts, id, action.reason, "Review document", "REVIEW", NotificationPriority.HIGH, now)
            }
            else -> Unit
        }
    }
    return NotificationPlanning(creates, ids, audits, review)
}
