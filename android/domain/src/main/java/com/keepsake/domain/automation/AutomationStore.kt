package com.keepsake.domain.automation

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

data class PendingEvent(val event: DomainEvent, val attempts: Int)

@Serializable
data class AutomationAuditEntry(
    val id: String, val accountId: String, val executionId: String? = null, val eventId: String? = null,
    val ruleId: String? = null, val phase: String, val message: String, val details: String? = null,
    val occurredAt: Long,
)

/** Account scoped ports for the automation engine and the Android UI. */
interface AutomationStore {
    suspend fun enqueueEvent(event: DomainEvent): Boolean
    suspend fun pendingEvents(now: Long, limit: Int): List<PendingEvent>
    suspend fun markEventProcessed(accountId: String, eventId: String, at: Long): Boolean
    suspend fun markEventRetry(accountId: String, eventId: String, error: String, nextAttemptAt: Long?, at: Long): Boolean
    suspend fun rules(accountId: String): List<AutomationRule>
    suspend fun rule(accountId: String, id: String): AutomationRule?
    suspend fun saveRule(rule: AutomationRule): Boolean
    suspend fun deleteRule(accountId: String, id: String): Boolean
    suspend fun insertExecution(execution: WorkflowExecution): Boolean
    suspend fun updateExecution(execution: WorkflowExecution): Boolean
    suspend fun execution(accountId: String, id: String): WorkflowExecution?
    suspend fun executions(accountId: String, limit: Int): List<WorkflowExecution>
    suspend fun reminders(accountId: String): List<AutomationReminder>
    suspend fun reminder(accountId: String, id: String): AutomationReminder?
    suspend fun saveReminder(reminder: AutomationReminder): Boolean
    suspend fun notifications(accountId: String): List<AutomationNotification>
    suspend fun notification(accountId: String, id: String): AutomationNotification?
    suspend fun saveNotification(notification: AutomationNotification): Boolean
    suspend fun suggestions(accountId: String): List<AutomationSuggestion>
    suspend fun suggestion(accountId: String, id: String): AutomationSuggestion?
    suspend fun saveSuggestion(suggestion: AutomationSuggestion): Boolean
    suspend fun appendAudit(entry: AutomationAuditEntry): Boolean
    suspend fun audits(accountId: String, limit: Int): List<AutomationAuditEntry>
    fun observeReminders(accountId: String): Flow<List<AutomationReminder>>
    fun observeNotifications(accountId: String): Flow<List<AutomationNotification>>
    fun observeRules(accountId: String): Flow<List<AutomationRule>>
    fun observeSuggestions(accountId: String): Flow<List<AutomationSuggestion>>
}

/** Loads authoritative document facts for one account and document. */
interface AutomationFactProvider {
    suspend fun factsFor(accountId: String, documentId: String): DocumentFacts?
}

interface AutomationAccountProvider {
    suspend fun activeAccountId(): String
}
