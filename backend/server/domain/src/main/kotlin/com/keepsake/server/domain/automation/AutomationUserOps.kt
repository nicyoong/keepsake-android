package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.util.UUID
fun AutomationService.listReminders(accountId: UUID) = repository.reminders(accountId.toString())
fun AutomationService.listNotifications(accountId: UUID) = repository.notifications(accountId.toString())
fun AutomationService.listSuggestions(accountId: UUID) = repository.suggestions(accountId.toString())
fun AutomationService.listExecutions(accountId: UUID, limit: Int = 50) = repository.executions(accountId.toString(), limit)
fun AutomationService.listAudits(accountId: UUID, limit: Int = 50) = repository.audits(accountId.toString(), limit)
private fun AutomationService.updateReminder(accountId: UUID, id: String, change: (ReminderRecord) -> ReminderRecord): ReminderRecord {
    val current = repository.reminder(accountId.toString(), id) ?: throw NotFoundException("REMINDER_NOT_FOUND", "Reminder not found")
    if (!current.active) throw BadRequestException("VALIDATION_FAILED", "Reminder is not active")
    return repository.saveReminder(change(current))
}
fun AutomationService.completeReminder(accountId: UUID, id: String) =
    updateReminder(accountId, id) { ReminderLifecycle.complete(it, accountId.toString(), clock()) }
fun AutomationService.dismissReminder(accountId: UUID, id: String) =
    updateReminder(accountId, id) { ReminderLifecycle.dismiss(it, accountId.toString(), clock()) }
fun AutomationService.snoozeReminder(accountId: UUID, id: String, until: Long): ReminderRecord {
    if (until <= clock()) throw BadRequestException("VALIDATION_FAILED", "Snooze must move forward")
    return updateReminder(accountId, id) { ReminderLifecycle.snooze(it, accountId.toString(), until, clock()) }
}
private fun AutomationService.notification(accountId: UUID, id: String): NotificationRecord =
    repository.notify(accountId.toString(), id) ?: throw NotFoundException("NOTIFICATION_NOT_FOUND", "Notification not found")
fun AutomationService.markNotificationRead(accountId: UUID, id: String): NotificationRecord =
    repository.saveNotification(NotificationLifecycle.markRead(notification(accountId, id), clock()))
fun AutomationService.dismissNotification(accountId: UUID, id: String): NotificationRecord =
    repository.saveNotification(NotificationLifecycle.dismiss(notification(accountId, id), clock()))
fun AutomationService.approveSuggestion(accountId: UUID, id: String): AutomationRule {
    val current = repository.suggestion(accountId.toString(), id) ?: throw NotFoundException("SUGGESTION_NOT_FOUND", "Suggestion not found")
    if (current.status != "PENDING") throw BadRequestException("VALIDATION_FAILED", "Suggestion is already decided")
    val rule = createRuleFromTemplate(accountId, current.template)
    repository.saveSuggestion(current.copy(status = "APPROVED", decidedAt = clock()))
    return rule
}
fun AutomationService.dismissSuggestion(accountId: UUID, id: String): SuggestionRecord {
    val current = repository.suggestion(accountId.toString(), id) ?: throw NotFoundException("SUGGESTION_NOT_FOUND", "Suggestion not found")
    if (current.status != "PENDING") throw BadRequestException("VALIDATION_FAILED", "Suggestion is already decided")
    return repository.saveSuggestion(current.copy(status = "DISMISSED", decidedAt = clock()))
}

object NotificationLifecycle {
    fun markRead(record: NotificationRecord, now: Long): NotificationRecord {
        if (record.status != NotificationStatus.DELIVERED) throw BadRequestException("VALIDATION_FAILED", "Only delivered notifications can be read")
        return record.copy(status = NotificationStatus.READ, readAt = now)
    }
    fun dismiss(record: NotificationRecord, now: Long): NotificationRecord {
        if (record.status !in setOf(NotificationStatus.DELIVERED, NotificationStatus.READ)) throw BadRequestException("VALIDATION_FAILED", "Notification cannot be dismissed")
        return record.copy(status = NotificationStatus.DISMISSED, dismissedAt = now)
    }
}
