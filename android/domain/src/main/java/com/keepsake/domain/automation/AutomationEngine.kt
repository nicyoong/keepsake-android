package com.keepsake.domain.automation

import java.time.Instant
import java.time.ZoneId

/** Reliable event consumer and workflow coordinator. All writes are idempotent by stable keys. */
class AutomationEngine(
    private val store: AutomationStore, private val facts: AutomationFactProvider,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zone: () -> ZoneId = { ZoneId.of("UTC") },
    private val normalizer: EventNormalizer = EventNormalizer(),
    private val ruleEngine: RuleEngine = RuleEngine(),
    private val planner: AutomationPlanner = AutomationPlanner(),
    private val retryPolicy: RetryPolicy = RetryPolicy(),
) {
    private val runner = WorkflowRunner(store, planner, retryPolicy, zone)

    suspend fun publish(event: DomainEvent): Boolean = store.enqueueEvent(normalizer.normalize(event))

    suspend fun processPending(limit: Int = 20): Int {
        val now = clock()
        val pending = store.pendingEvents(now, limit)
        pending.forEach { processItem(it, now) }
        return pending.size
    }

    private suspend fun processItem(item: PendingEvent, now: Long) {
        val event = item.event
        val normalized = runCatching { normalizer.normalize(event) }.getOrElse {
            val attempts = item.attempts + 1
            val canRetry = retryPolicy.canRetry(attempts)
            store.markEventRetry(event.accountId, event.id, "Invalid event", if (canRetry) now + retryPolicy.nextDelayMs(attempts) else null, now)
            audit(event.accountId, event.id, "EVENT_REJECTED", "Event was rejected", now)
            return
        }
        val documentId = normalized.payload["documentId"] ?: normalized.aggregateId
        val facts = facts.factsFor(normalized.accountId, documentId) ?: facts.factsFor(normalized.accountId, normalized.aggregateId)
        if (facts == null) { store.markEventProcessed(normalized.accountId, normalized.id, now); return }
        val today = Instant.ofEpochMilli(normalized.occurredAt).atZone(zone()).toLocalDate()
        val matches = ruleEngine.matches(normalized, facts, store.rules(normalized.accountId), today)
        var retryAt: Long? = null
        for (match in matches) retryAt = listOfNotNull(retryAt, runner.run(normalized, match, now)).minOrNull()
        if (matches.isEmpty()) audit(normalized.accountId, normalized.id, "NO_MATCH", "No active rule matched", now)
        if (retryAt != null) store.markEventRetry(normalized.accountId, normalized.id, "Workflow action failed", retryAt, now)
        else store.markEventProcessed(normalized.accountId, normalized.id, now)
    }

    suspend fun cancelExecution(accountId: String, executionId: String, now: Long = clock()): WorkflowExecution? {
        val execution = store.execution(accountId, executionId) ?: return null
        if (execution.isTerminal) return execution
        val cancelled = execution.transition(WorkflowState.CANCELLED, now, "Cancelled by user")
        store.updateExecution(cancelled)
        store.appendAudit(workflowAudit(executionId, accountId, execution.eventId, execution.ruleId, "WORKFLOW_CANCELLED", "Cancelled by user", now))
        return cancelled
    }

    private suspend fun audit(accountId: String, eventId: String?, phase: String, message: String, now: Long) {
        store.appendAudit(AutomationAuditEntry("audit:${eventId ?: now}:$phase", accountId, eventId = eventId, phase = phase, message = message, occurredAt = now))
    }
}
