package com.keepsake.server.domain.automation

import java.time.ZoneId

/** Builds idempotent reminder and notification plans for one matched rule. */
class AutomationPlanner {

    fun plan(
        match: RuleMatch, existingReminders: List<ReminderRecord>,
        existingNotifications: List<NotificationRecord>, now: Long, accountZone: ZoneId,
    ): AutomationPlan {
        val rule = match.rule; val facts = match.facts; val dateField = match.confirmedDateField()
        val zone = defaultZone(rule, accountZone)
        val reminderIds = existingReminders.filter { it.accountId == facts.accountId }.map { it.id }.toSet()
        val notificationIds = existingNotifications.filter { it.accountId == facts.accountId }.map { it.id }.toSet()
        val creates = mutableListOf<ReminderRecord>(); val cancels = mutableListOf<ReminderRecord>()
        val notifications = mutableListOf<NotificationRecord>(); val suppressed = mutableListOf<NotificationRecord>()
        val audits = mutableListOf<String>(); val activeReminderIds = mutableSetOf<String>()
        val activeNotificationIds = mutableSetOf<String>(); var review = false

        fun immediate(prefix: String, index: Int, title: String, body: String, category: String) {
            val id = "$prefix:${rule.id}:${facts.documentId}:$index"
            activeNotificationIds += id
            if (id !in notificationIds) notifications += notificationFor(facts, id, title, body, category, NotificationStatus.DELIVERED, now, now)
        }
        rule.actions.forEachIndexed { index, action ->
            when (action) {
                is RuleAction.CreateReminder -> {
                    val triggers = triggersFor(dateField, facts, action.leadDays, action.hour, zone, now)
                    if (triggers == null) { review = true; audits += "No confirmed date for rule ${rule.id}" }
                    else triggers.forEach { trigger ->
                        val id = "rem:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                        activeReminderIds += id
                        if (id !in reminderIds) creates += reminderFor(facts, rule, id, trigger, action.title, now)
                    }
                }
                is RuleAction.CreateFollowUpTask -> {
                    val triggers = triggersFor(dateField, facts, listOf(action.leadDays), 9, zone, now)
                    if (triggers == null) { review = true; audits += "No confirmed date for follow up ${action.title}" }
                    else triggers.forEach { trigger ->
                        val id = "task:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                        activeReminderIds += id
                        if (id !in reminderIds) creates += reminderFor(facts, rule, id, trigger, action.title, now)
                    }
                }
                is RuleAction.ScheduleNotification -> {
                    val triggers = triggersFor(dateField, facts, action.leadDays, action.hour, zone, now)
                    if (triggers == null) { review = true; audits += "No confirmed date for notification in rule ${rule.id}" }
                    else triggers.forEach { trigger ->
                        val id = "ntf:${rule.id}:${facts.documentId}:${dateField!!.first}:${trigger.localDate}:${trigger.offsetDays}"
                        activeNotificationIds += id
                        if (id !in notificationIds) {
                            notifications += notificationFor(facts, id, action.title ?: rule.name, "Review ${rule.name.lowercase()}", "AUTOMATION", NotificationStatus.SCHEDULED, trigger.atEpochMs, now, "ANDROID")
                        }
                    }
                }
                is RuleAction.CreateInboxItem -> immediate("inbox", index, action.title, action.body ?: rule.description, "INBOX")
                is RuleAction.SendInAppNotification -> immediate("inapp", index, action.title, action.body ?: rule.description, "IN_APP")
                is RuleAction.MarkForReview -> immediate("review", index, action.reason, "Review document", "REVIEW")
                is RuleAction.UpdateWorkflowState -> audits += "Workflow state note: ${action.state}"
            }
        }
        existingReminders.filter {
            it.accountId == facts.accountId && it.ruleId == rule.id && it.documentId == facts.documentId && it.active && it.id !in activeReminderIds
        }.forEach { cancels += ReminderLifecycle.cancel(it, facts.accountId, now) }
        existingNotifications.filter {
            it.accountId == facts.accountId && it.status == NotificationStatus.SCHEDULED && it.dedupeKey.startsWith("ntf:${rule.id}:") && it.id !in activeNotificationIds
        }.forEach { suppressed += it.copy(status = NotificationStatus.SUPPRESSED) }
        return AutomationPlan(creates, cancels, notifications, suppressed, audits, review)
    }
}
