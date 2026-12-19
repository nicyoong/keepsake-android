package com.keepsake.domain.automation

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAutomationStore : AutomationStore {
    private data class EventRow(val event: DomainEvent, val attempts: Int = 0, val processed: Boolean = false, val dead: Boolean = false, val nextAttemptAt: Long = 0L)
    private val eventRows = linkedMapOf<String, EventRow>()
    private val ruleRows = linkedMapOf<String, AutomationRule>()
    private val executionRows = linkedMapOf<String, WorkflowExecution>()
    private val reminderRows = MutableStateFlow<Map<String, AutomationReminder>>(emptyMap())
    private val notificationRows = MutableStateFlow<Map<String, AutomationNotification>>(emptyMap())
    private val suggestionRows = linkedMapOf<String, AutomationSuggestion>()
    private val auditRows = mutableListOf<AutomationAuditEntry>()
    var failReminderSaves = false

    fun reminderList(): List<AutomationReminder> = reminderRows.value.values.toList()
    fun notificationList(): List<AutomationNotification> = notificationRows.value.values.toList()
    fun storedAudits(): List<AutomationAuditEntry> = auditRows.toList()

    override suspend fun enqueueEvent(event: DomainEvent): Boolean {
        if (eventRows.containsKey(event.id)) return false
        eventRows[event.id] = EventRow(event); return true
    }
    override suspend fun pendingEvents(now: Long, limit: Int): List<PendingEvent> = eventRows.values
        .filter { !it.processed && !it.dead && it.nextAttemptAt <= now }.take(limit).map { PendingEvent(it.event, it.attempts) }
    override suspend fun markEventProcessed(accountId: String, eventId: String, at: Long): Boolean = updateEvent(accountId, eventId) { it.copy(processed = true) }
    override suspend fun markEventRetry(accountId: String, eventId: String, error: String, nextAttemptAt: Long?, at: Long): Boolean =
        updateEvent(accountId, eventId) { it.copy(attempts = it.attempts + 1, dead = nextAttemptAt == null, nextAttemptAt = nextAttemptAt ?: it.nextAttemptAt) }
    private fun updateEvent(accountId: String, id: String, change: (EventRow) -> EventRow): Boolean {
        val row = eventRows[id] ?: return false
        if (row.event.accountId != accountId) return false
        eventRows[id] = change(row); return true
    }

    override suspend fun rules(accountId: String) = ruleRows.values.filter { it.accountId == accountId }
    override suspend fun rule(accountId: String, id: String) = ruleRows[id]?.takeIf { it.accountId == accountId }
    override suspend fun saveRule(rule: AutomationRule): Boolean { ruleRows[rule.id] = rule; return true }
    override suspend fun deleteRule(accountId: String, id: String): Boolean = rule(accountId, id)?.let { ruleRows.remove(it.id) != null } ?: false

    override suspend fun insertExecution(execution: WorkflowExecution): Boolean {
        if (executionRows.containsKey(execution.id)) return false
        executionRows[execution.id] = execution; return true
    }
    override suspend fun updateExecution(execution: WorkflowExecution): Boolean {
        if (executionRows[execution.id]?.accountId != execution.accountId) return false
        executionRows[execution.id] = execution; return true
    }
    override suspend fun execution(accountId: String, id: String) = executionRows[id]?.takeIf { it.accountId == accountId }
    override suspend fun executions(accountId: String, limit: Int) = executionRows.values.filter { it.accountId == accountId }.take(limit)

    override suspend fun reminders(accountId: String) = reminderRows.value.values.filter { it.accountId == accountId }
    override suspend fun reminder(accountId: String, id: String) = reminderRows.value[id]?.takeIf { it.accountId == accountId }
    override suspend fun saveReminder(reminder: AutomationReminder): Boolean {
        if (failReminderSaves) throw IllegalStateException("reminder store unavailable")
        reminderRows.value = reminderRows.value + (reminder.id to reminder); return true
    }
    override suspend fun notifications(accountId: String) = notificationRows.value.values.filter { it.accountId == accountId }
    override suspend fun notification(accountId: String, id: String) = notificationRows.value[id]?.takeIf { it.accountId == accountId }
    override suspend fun saveNotification(notification: AutomationNotification): Boolean {
        notificationRows.value = notificationRows.value + (notification.id to notification); return true
    }
    override suspend fun suggestions(accountId: String) = suggestionRows.values.filter { it.accountId == accountId }
    override suspend fun suggestion(accountId: String, id: String) = suggestionRows[id]?.takeIf { it.accountId == accountId }
    override suspend fun saveSuggestion(suggestion: AutomationSuggestion): Boolean { suggestionRows[suggestion.id] = suggestion; return true }
    override suspend fun appendAudit(entry: AutomationAuditEntry): Boolean { auditRows.removeAll { it.id == entry.id }; auditRows += entry; return true }
    override suspend fun audits(accountId: String, limit: Int) = auditRows.filter { it.accountId == accountId }.takeLast(limit)

    override fun observeReminders(accountId: String): Flow<List<AutomationReminder>> = reminderRows.map { rows -> rows.values.filter { it.accountId == accountId } }
    override fun observeNotifications(accountId: String): Flow<List<AutomationNotification>> = notificationRows.map { rows -> rows.values.filter { it.accountId == accountId } }
    override fun observeRules(accountId: String): Flow<List<AutomationRule>> = MutableStateFlow(ruleRows.values.filter { it.accountId == accountId })
    override fun observeSuggestions(accountId: String): Flow<List<AutomationSuggestion>> = MutableStateFlow(suggestionRows.values.filter { it.accountId == accountId })
}

class FakeFactsProvider : AutomationFactProvider {
    val facts = mutableMapOf<Pair<String, String>, DocumentFacts>()
    override suspend fun factsFor(accountId: String, documentId: String): DocumentFacts? = facts[accountId to documentId]
}
