package com.keepsake.domain.automation

import java.time.ZoneId

/** Runs one matched rule with idempotent execution identity and bounded durable retries. */
class WorkflowRunner(
    private val store: AutomationStore, private val planner: AutomationPlanner,
    private val retryPolicy: RetryPolicy, private val zone: () -> ZoneId,
) {
    suspend fun run(event: DomainEvent, match: RuleMatch, now: Long): Long? {
        val executionId = "exec:${event.id}:${match.rule.id}"
        val existing = store.execution(event.accountId, executionId)
        val current = when {
            existing == null -> {
                val fresh = WorkflowExecution(
                    id = executionId, accountId = event.accountId, eventId = event.id,
                    ruleId = match.rule.id, ruleVersion = match.rule.version, idempotencyKey = executionId,
                )
                if (!store.insertExecution(fresh)) return null
                fresh.transition(WorkflowState.RUNNING, now)
            }
            existing.isTerminal || existing.state == WorkflowState.REQUIRES_REVIEW -> return null
            !retryPolicy.canRetry(existing.attemptCount) -> {
                if (existing.state == WorkflowState.RETRYING) {
                    store.updateExecution(existing.transition(WorkflowState.FAILED, now, existing.failure ?: "Retry limit reached"))
                }
                return null
            }
            existing.state == WorkflowState.RETRYING -> existing.transition(WorkflowState.RUNNING, now)
            existing.state == WorkflowState.RUNNING ->
                existing.transition(WorkflowState.RETRYING, now, existing.failure).transition(WorkflowState.RUNNING, now)
            else -> existing.transition(WorkflowState.RUNNING, now)
        }
        store.updateExecution(current)
        return try {
            val plan = planner.plan(match, store.reminders(event.accountId), store.notifications(event.accountId), now, zone())
            plan.cancelReminders.forEach { store.saveReminder(it) }
            plan.createReminders.forEach { store.saveReminder(it) }
            plan.suppressNotifications.forEach { store.saveNotification(it) }
            plan.createNotifications.forEach { store.saveNotification(it) }
            val finalState = if (plan.requiresReview) WorkflowState.REQUIRES_REVIEW else WorkflowState.COMPLETED
            val done = current.transition(finalState, now, if (plan.requiresReview) "A confirmed date is required" else null)
                .copy(resultReferences = plan.createReminders.map { it.id } + plan.createNotifications.map { it.id })
            store.updateExecution(done)
            store.appendAudit(workflowAudit(executionId, event.accountId, event.id, match.rule.id, "WORKFLOW_${finalState.name}", "Workflow $finalState", now))
            plan.auditMessages.forEachIndexed { index, message ->
                store.appendAudit(workflowAudit("audit:$executionId:$index", event.accountId, event.id, match.rule.id, "PLAN", message, now, executionId))
            }
            null
        } catch (error: Throwable) {
            val canRetry = retryPolicy.canRetry(current.attemptCount)
            val delay = if (canRetry) retryPolicy.nextDelayMs(current.attemptCount) else 0L
            val next = if (canRetry) {
                current.transition(WorkflowState.RETRYING, now, error.javaClass.simpleName).copy(nextAttemptAt = now + delay)
            } else current.transition(WorkflowState.FAILED, now, error.javaClass.simpleName)
            store.updateExecution(next)
            store.appendAudit(workflowAudit(executionId, event.accountId, event.id, match.rule.id, "WORKFLOW_${next.state.name}", "Workflow ${next.state}", now))
            if (canRetry) now + delay else null
        }
    }
}
