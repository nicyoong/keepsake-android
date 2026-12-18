package com.keepsake.core.database

import com.keepsake.domain.automation.AutomationAuditEntry
import com.keepsake.domain.automation.AutomationNotification
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.AutomationSuggestion
import kotlinx.serialization.encodeToString

class AutomationActivityRoomStore(private val dao: AutomationDao) {
    suspend fun reminders(accountId: String): List<AutomationReminder> = dao.records(accountId, "REMINDER").map { decodeJson<AutomationReminder>(it) }
    suspend fun reminder(accountId: String, id: String): AutomationReminder? = dao.record(accountId, "REMINDER", id)?.let { decodeJson<AutomationReminder>(it) }
    suspend fun saveReminder(reminder: AutomationReminder): Boolean = save(reminder.accountId, "REMINDER", reminder.id, reminder.id,
        reminder.status.name, reminder.dueAt, "${reminder.dueAt}:${reminder.id}", AutomationDbJson.encodeToString(reminder))
    suspend fun notifications(accountId: String): List<AutomationNotification> = dao.records(accountId, "NOTIFICATION").map { decodeJson<AutomationNotification>(it) }
    suspend fun notification(accountId: String, id: String): AutomationNotification? = dao.record(accountId, "NOTIFICATION", id)?.let { decodeJson<AutomationNotification>(it) }
    suspend fun saveNotification(notification: AutomationNotification): Boolean = save(notification.accountId, "NOTIFICATION", notification.id,
        notification.dedupeKey, notification.status.name, notification.scheduledAt, "${notification.scheduledAt}:${notification.id}",
        AutomationDbJson.encodeToString(notification))
    suspend fun suggestions(accountId: String): List<AutomationSuggestion> = dao.records(accountId, "SUGGESTION").map { decodeJson<AutomationSuggestion>(it) }
    suspend fun suggestion(accountId: String, id: String): AutomationSuggestion? = dao.record(accountId, "SUGGESTION", id)?.let { decodeJson<AutomationSuggestion>(it) }
    suspend fun saveSuggestion(suggestion: AutomationSuggestion): Boolean = save(suggestion.accountId, "SUGGESTION", suggestion.id,
        suggestion.dedupeKey, suggestion.status.name, null, suggestion.id, AutomationDbJson.encodeToString(suggestion))
    suspend fun appendAudit(entry: AutomationAuditEntry): Boolean {
        val row = AutomationRecordEntity(entry.accountId, "AUDIT", entry.id, entry.id, status = entry.phase,
            sortKey = "${entry.occurredAt}:${entry.id}", payloadJson = AutomationDbJson.encodeToString(entry))
        return dao.insertIfAbsent(row) >= 0
    }
    suspend fun audits(accountId: String, limit: Int): List<AutomationAuditEntry> =
        dao.records(accountId, "AUDIT").sortedByDescending { it.sortKey }.take(limit).map { decodeJson<AutomationAuditEntry>(it) }

    private suspend fun save(accountId: String, kind: String, id: String, dedupeKey: String, status: String,
        dueAt: Long?, sortKey: String, payload: String): Boolean {
        val row = AutomationRecordEntity(accountId, kind, id, dedupeKey, status, dueAt, sortKey = sortKey, payloadJson = payload)
        if (dao.record(accountId, kind, id) == null) return dao.insertIfAbsent(row) >= 0
        dao.upsert(row); return true
    }
}
