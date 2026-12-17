package com.keepsake.domain.automation

import java.time.ZoneId

/** Turns one rule match into idempotent reminder and notification records. */
class AutomationPlanner {

    fun plan(
        match: RuleMatch,
        existingReminders: List<AutomationReminder>,
        existingNotifications: List<AutomationNotification>,
        now: Long,
        accountZone: ZoneId,
    ): AutomationPlan {
        val facts = match.facts
        val rule = match.rule
        val dateField = match.confirmedDateField()
        val reminderIds = existingReminders.filter { it.accountId == facts.accountId }.map { it.id }.toSet()
        val notificationIds = existingNotifications.filter { it.accountId == facts.accountId }.map { it.id }.toSet()
        val reminders = planReminders(match, dateField, reminderIds, now, accountZone)
        val notifications = planNotifications(match, dateField, notificationIds, now, accountZone)
        val cancels = existingReminders.filter {
            it.accountId == facts.accountId && it.ruleId == rule.id && it.documentId == facts.documentId &&
                it.status in AutomationReminder.ACTIVE && it.id !in reminders.ids
        }.map { ReminderManager.cancel(it, facts.accountId, now, "Superseded schedule") }
        val suppressed = existingNotifications.filter {
            it.accountId == facts.accountId && it.status == NotificationStatus.SCHEDULED &&
                it.dedupeKey.startsWith("ntf:${rule.id}:") && it.id !in notifications.ids
        }.map { it.suppress() }
        return AutomationPlan(
            createReminders = reminders.creates,
            cancelReminders = cancels,
            createNotifications = notifications.creates,
            suppressNotifications = suppressed,
            auditMessages = reminders.audits + notifications.audits,
            requiresReview = reminders.requiresReview || notifications.requiresReview,
        )
    }
}
