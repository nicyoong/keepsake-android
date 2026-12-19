package com.keepsake.server.domain.automation

/** Account scoped persistence port. Ownership and idempotency are enforced by storage. */
interface AutomationRepository {
    fun enqueueEvent(event: DomainEvent): Boolean
    fun pendingEvents(now: Long, limit: Int): List<PendingEvent>
    fun markEventProcessed(accountId: String, eventId: String, now: Long): Boolean
    fun markEventRetry(accountId: String, eventId: String, nextAttemptAt: Long?, deadLetter: Boolean, now: Long): Boolean
    fun rules(accountId: String): List<AutomationRule>
    fun rule(accountId: String, id: String): AutomationRule?
    fun saveRule(rule: AutomationRule): AutomationRule
    fun deleteRule(accountId: String, id: String): Boolean
    fun insertExecution(execution: ExecutionRecord): Boolean
    fun execution(accountId: String, id: String): ExecutionRecord?
    fun updateExecution(execution: ExecutionRecord): Boolean
    fun executions(accountId: String, limit: Int): List<ExecutionRecord>
    fun reminders(accountId: String): List<ReminderRecord>
    fun reminder(accountId: String, id: String): ReminderRecord?
    fun saveReminder(reminder: ReminderRecord): ReminderRecord
    fun notifications(accountId: String): List<NotificationRecord>
    fun notify(accountId: String, id: String): NotificationRecord?
    fun saveNotification(notification: NotificationRecord): NotificationRecord
    fun suggestions(accountId: String): List<SuggestionRecord>
    fun suggestion(accountId: String, id: String): SuggestionRecord?
    fun saveSuggestion(suggestion: SuggestionRecord): SuggestionRecord
    fun appendAudit(record: AuditRecord)
    fun audits(accountId: String, limit: Int): List<AuditRecord>
    fun documentOwned(accountId: String, documentId: String): Boolean
    fun accountsWithDueNotifications(now: Long): List<String>
}
