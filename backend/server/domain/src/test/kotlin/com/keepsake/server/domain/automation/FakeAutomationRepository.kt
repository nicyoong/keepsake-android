package com.keepsake.server.domain.automation

class FakeAutomationRepository : AutomationRepository {
    private data class EventRow(val event: DomainEvent, val attempts: Int = 0, val processed: Boolean = false, val dead: Boolean = false, val nextAttemptAt: Long = 0)
    private val events = linkedMapOf<String, EventRow>()
    private val ruleRows = linkedMapOf<String, AutomationRule>()
    private val executions = linkedMapOf<String, ExecutionRecord>()
    private val reminderRows = linkedMapOf<String, ReminderRecord>()
    private val notificationRows = linkedMapOf<String, NotificationRecord>()
    private val suggestionRows = linkedMapOf<String, SuggestionRecord>()
    private val auditRows = mutableListOf<AuditRecord>()
    val ownedDocuments = mutableSetOf<String>()
    var failReminderSave = false

    override fun enqueueEvent(event: DomainEvent): Boolean {
        if (events.containsKey(event.id)) return false
        events[event.id] = EventRow(event); return true
    }
    override fun pendingEvents(now: Long, limit: Int) = events.values.filter { !it.processed && !it.dead && it.nextAttemptAt <= now }.take(limit).map { PendingEvent(it.event, it.attempts) }
    override fun markEventProcessed(accountId: String, eventId: String, now: Long) = updateEvent(accountId, eventId) { it.copy(processed = true) }
    override fun markEventRetry(accountId: String, eventId: String, nextAttemptAt: Long?, deadLetter: Boolean, now: Long) =
        updateEvent(accountId, eventId) { it.copy(attempts = it.attempts + 1, dead = deadLetter, nextAttemptAt = nextAttemptAt ?: it.nextAttemptAt) }
    private fun updateEvent(accountId: String, id: String, change: (EventRow) -> EventRow): Boolean {
        val row = events[id] ?: return false
        if (row.event.accountId != accountId) return false
        events[id] = change(row); return true
    }
    override fun rules(accountId: String) = ruleRows.values.filter { it.accountId == accountId }
    override fun rule(accountId: String, id: String) = ruleRows[id]?.takeIf { it.accountId == accountId }
    override fun saveRule(rule: AutomationRule) = rule.also { ruleRows[it.id] = it }
    override fun deleteRule(accountId: String, id: String) = rule(accountId, id)?.let { ruleRows.remove(it.id) != null } ?: false
    override fun insertExecution(execution: ExecutionRecord): Boolean {
        if (executions.containsKey(execution.id)) return false
        executions[execution.id] = execution; return true
    }
    override fun execution(accountId: String, id: String) = executions[id]?.takeIf { it.accountId == accountId }
    override fun updateExecution(execution: ExecutionRecord): Boolean {
        if (executions[execution.id]?.accountId != execution.accountId) return false
        executions[execution.id] = execution; return true
    }
    override fun executions(accountId: String, limit: Int) = executions.values.filter { it.accountId == accountId }.take(limit)
    override fun reminders(accountId: String) = reminderRows.values.filter { it.accountId == accountId }
    override fun reminder(accountId: String, id: String) = reminderRows[id]?.takeIf { it.accountId == accountId }
    override fun saveReminder(reminder: ReminderRecord): ReminderRecord {
        if (failReminderSave) throw IllegalStateException("store unavailable")
        reminderRows[reminder.id] = reminder; return reminder
    }
    override fun notifications(accountId: String) = notificationRows.values.filter { it.accountId == accountId }
    override fun notify(accountId: String, id: String) = notificationRows[id]?.takeIf { it.accountId == accountId }
    override fun saveNotification(notification: NotificationRecord) = notification.also { notificationRows[it.id] = it }
    override fun suggestions(accountId: String) = suggestionRows.values.filter { it.accountId == accountId }
    override fun suggestion(accountId: String, id: String) = suggestionRows[id]?.takeIf { it.accountId == accountId }
    override fun saveSuggestion(suggestion: SuggestionRecord) = suggestion.also { suggestionRows[it.id] = it }
    override fun appendAudit(record: AuditRecord) { auditRows += record }
    override fun audits(accountId: String, limit: Int) = auditRows.filter { it.accountId == accountId }.takeLast(limit)
    override fun documentOwned(accountId: String, documentId: String) = "$accountId:$documentId" in ownedDocuments
    override fun accountsWithDueNotifications(now: Long) = notificationRows.values.filter { it.status == NotificationStatus.SCHEDULED && it.scheduledAt <= now }.map { it.accountId }.distinct()
}
