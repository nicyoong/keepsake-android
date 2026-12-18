package com.keepsake.core.database

import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.DomainEvent
import com.keepsake.domain.automation.PendingEvent
import com.keepsake.domain.automation.WorkflowExecution
import kotlinx.serialization.encodeToString

class AutomationEventRoomStore(private val dao: AutomationDao) {
    suspend fun enqueueEvent(event: DomainEvent): Boolean = dao.insertIfAbsent(
        AutomationRecordEntity(event.accountId, "EVENT", event.id, event.id, status = event.type.name,
            sortKey = "${event.occurredAt}:${event.id}", payloadJson = AutomationDbJson.encodeToString(event)),
    ) >= 0

    suspend fun pendingEvents(now: Long, limit: Int): List<PendingEvent> = dao.pendingEvents(now, limit).map {
        PendingEvent(decodeJson<DomainEvent>(it), it.attempts)
    }

    suspend fun markEventProcessed(accountId: String, eventId: String, at: Long): Boolean = dao.markEventProcessed(accountId, eventId, at) > 0

    suspend fun markEventRetry(accountId: String, eventId: String, error: String, nextAttemptAt: Long?, at: Long): Boolean =
        dao.markEventRetry(accountId, eventId, nextAttemptAt) > 0

    suspend fun rules(accountId: String): List<AutomationRule> = dao.records(accountId, "RULE").map { decodeJson<AutomationRule>(it) }

    suspend fun rule(accountId: String, id: String): AutomationRule? = dao.record(accountId, "RULE", id)?.let { decodeJson<AutomationRule>(it) }

    suspend fun saveRule(rule: AutomationRule): Boolean {
        val row = AutomationRecordEntity(rule.accountId, "RULE", rule.id, rule.id, status = if (rule.enabled) "ENABLED" else "DISABLED",
            sortKey = "${rule.createdAt}:${rule.id}", payloadJson = AutomationDbJson.encodeToString(rule))
        if (dao.record(rule.accountId, "RULE", rule.id) == null) return dao.insertIfAbsent(row) >= 0
        dao.upsert(row); return true
    }

    suspend fun deleteRule(accountId: String, id: String): Boolean = dao.delete(accountId, "RULE", id) > 0

    suspend fun insertExecution(execution: WorkflowExecution): Boolean = dao.insertIfAbsent(
        executionRow(execution),
    ) >= 0

    suspend fun updateExecution(execution: WorkflowExecution): Boolean {
        val existing = dao.record(execution.accountId, "EXECUTION", execution.id) ?: return false
        dao.upsert(executionRow(execution).copy(processedAt = existing.processedAt)); return true
    }

    suspend fun execution(accountId: String, id: String): WorkflowExecution? = dao.record(accountId, "EXECUTION", id)?.let { decodeJson<WorkflowExecution>(it) }

    suspend fun executions(accountId: String, limit: Int): List<WorkflowExecution> =
        dao.records(accountId, "EXECUTION").sortedByDescending { it.sortKey }.take(limit).map { decodeJson<WorkflowExecution>(it) }

    private fun executionRow(execution: WorkflowExecution) = AutomationRecordEntity(
        execution.accountId, "EXECUTION", execution.id, execution.id, status = execution.state.name,
        processedAt = execution.completedAt, nextAttemptAt = execution.nextAttemptAt, attempts = execution.attemptCount,
        sortKey = "${execution.id}", payloadJson = AutomationDbJson.encodeToString(execution),
    )
}
