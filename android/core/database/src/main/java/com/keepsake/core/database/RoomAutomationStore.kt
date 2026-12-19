package com.keepsake.core.database

import com.keepsake.domain.automation.AutomationAuditEntry
import com.keepsake.domain.automation.AutomationNotification
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.AutomationStore
import com.keepsake.domain.automation.AutomationSuggestion
import com.keepsake.domain.automation.DomainEvent
import com.keepsake.domain.automation.PendingEvent
import com.keepsake.domain.automation.WorkflowExecution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomAutomationStore(dao: AutomationDao) : AutomationStore {
    private val events = AutomationEventRoomStore(dao)
    private val activity = AutomationActivityRoomStore(dao)
    private val flowDao = dao
    override suspend fun enqueueEvent(event: DomainEvent) = events.enqueueEvent(event)
    override suspend fun pendingEvents(now: Long, limit: Int): List<PendingEvent> = events.pendingEvents(now, limit)
    override suspend fun markEventProcessed(accountId: String, eventId: String, at: Long) = events.markEventProcessed(accountId, eventId, at)
    override suspend fun markEventRetry(accountId: String, eventId: String, error: String, nextAttemptAt: Long?, at: Long) = events.markEventRetry(accountId, eventId, error, nextAttemptAt, at)
    override suspend fun rules(accountId: String): List<AutomationRule> = events.rules(accountId)
    override suspend fun rule(accountId: String, id: String): AutomationRule? = events.rule(accountId, id)
    override suspend fun saveRule(rule: AutomationRule) = events.saveRule(rule)
    override suspend fun deleteRule(accountId: String, id: String) = events.deleteRule(accountId, id)
    override suspend fun insertExecution(execution: WorkflowExecution) = events.insertExecution(execution)
    override suspend fun updateExecution(execution: WorkflowExecution) = events.updateExecution(execution)
    override suspend fun execution(accountId: String, id: String): WorkflowExecution? = events.execution(accountId, id)
    override suspend fun executions(accountId: String, limit: Int): List<WorkflowExecution> = events.executions(accountId, limit)
    override suspend fun reminders(accountId: String): List<AutomationReminder> = activity.reminders(accountId)
    override suspend fun reminder(accountId: String, id: String): AutomationReminder? = activity.reminder(accountId, id)
    override suspend fun saveReminder(reminder: AutomationReminder) = activity.saveReminder(reminder)
    override suspend fun notifications(accountId: String): List<AutomationNotification> = activity.notifications(accountId)
    override suspend fun notification(accountId: String, id: String): AutomationNotification? = activity.notification(accountId, id)
    override suspend fun saveNotification(notification: AutomationNotification) = activity.saveNotification(notification)
    override suspend fun suggestions(accountId: String): List<AutomationSuggestion> = activity.suggestions(accountId)
    override suspend fun suggestion(accountId: String, id: String): AutomationSuggestion? = activity.suggestion(accountId, id)
    override suspend fun saveSuggestion(suggestion: AutomationSuggestion) = activity.saveSuggestion(suggestion)
    override suspend fun appendAudit(entry: AutomationAuditEntry) = activity.appendAudit(entry)
    override suspend fun audits(accountId: String, limit: Int): List<AutomationAuditEntry> = activity.audits(accountId, limit)
    override fun observeReminders(accountId: String): Flow<List<AutomationReminder>> =
        flowDao.observe(accountId, "REMINDER").map { rows -> rows.map { decodeJson<AutomationReminder>(it) } }
    override fun observeNotifications(accountId: String): Flow<List<AutomationNotification>> =
        flowDao.observe(accountId, "NOTIFICATION").map { rows -> rows.map { decodeJson<AutomationNotification>(it) } }
    override fun observeRules(accountId: String): Flow<List<AutomationRule>> =
        flowDao.observe(accountId, "RULE").map { rows -> rows.map { decodeJson<AutomationRule>(it) } }
    override fun observeSuggestions(accountId: String): Flow<List<AutomationSuggestion>> =
        flowDao.observe(accountId, "SUGGESTION").map { rows -> rows.map { decodeJson<AutomationSuggestion>(it) } }
}

class RoomAutomationFactProvider(private val dao: AutomationDao) : com.keepsake.domain.automation.AutomationFactProvider {
    override suspend fun factsFor(accountId: String, documentId: String): com.keepsake.domain.automation.DocumentFacts? {
        val fields = dao.fields(documentId)
        if (fields.isEmpty() && dao.category(documentId) == null) return null
        val dates = fields.mapNotNull { field -> runCatching { java.time.LocalDate.parse(field.value) }.getOrNull()?.let { field.fieldName to it } }.toMap()
        val confirmed = fields.filter { it.status.equals("CONFIRMED", true) || it.status.equals("USER_CONFIRMED", true) }.map { it.fieldName }.toSet()
        return com.keepsake.domain.automation.DocumentFacts(
            accountId = accountId, documentId = documentId, category = dao.category(documentId) ?: "UNKNOWN",
            fieldTypes = fields.map { it.fieldName }.toSet(), confirmedFieldTypes = confirmed,
            dates = dates, confirmedDates = confirmed.filter { it in dates }.toSet(),
        )
    }
}
