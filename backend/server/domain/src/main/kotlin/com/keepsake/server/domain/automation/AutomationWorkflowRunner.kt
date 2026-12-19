package com.keepsake.server.domain.automation

import java.time.ZoneId

/** Executes one rule match with durable execution identity and bounded retry metadata. */
class AutomationWorkflowRunner(
    private val repository: AutomationRepository, private val planner: AutomationPlanner = AutomationPlanner(),
) {
    fun run(event: DomainEvent, match: RuleMatch, now: Long, zone: ZoneId): Long? {
        val executionId = "${event.id}:${match.rule.id}"
        val existing = repository.execution(event.accountId, executionId)
        val current = if (existing == null) {
            val created = ExecutionRecord(executionId, event.accountId, event.id, match.rule.id, ruleVersion = match.rule.version)
            if (!repository.insertExecution(created)) return null
            created.start(now)
        } else {
            if (existing.terminal || existing.state == WorkflowState.REQUIRES_REVIEW) return null
            if (!RetryPolicy.canRetry(existing.attemptCount, match.rule.execution.maxAttempts)) {
                if (existing.state == WorkflowState.RETRYING) repository.updateExecution(existing.complete(WorkflowState.FAILED, now, "Retry limit reached"))
                return null
            }
            if (existing.state == WorkflowState.RUNNING) return null
            existing.start(now)
        }
        repository.updateExecution(current)
        return try {
            val plan = planner.plan(match, repository.reminders(event.accountId), repository.notifications(event.accountId), now, zone)
            plan.cancelReminders.forEach { repository.saveReminder(it) }
            plan.createReminders.forEach { repository.saveReminder(it) }
            plan.suppressNotifications.forEach { repository.saveNotification(it) }
            plan.createNotifications.forEach { repository.saveNotification(it) }
            val finalState = if (plan.requiresReview) WorkflowState.REQUIRES_REVIEW else WorkflowState.COMPLETED
            val done = current.complete(finalState, now, if (plan.requiresReview) "A confirmed date is required" else null)
                .copy(resultReferences = plan.createReminders.map { it.id } + plan.createNotifications.map { it.id })
            repository.updateExecution(done)
            audit(event.accountId, executionId, event.id, match.rule.id, "WORKFLOW_${finalState.name}", "Workflow $finalState", now)
            plan.audits.forEach { audit(event.accountId, executionId, event.id, match.rule.id, "PLAN", it, now) }
            null
        } catch (error: Throwable) {
            val canRetry = RetryPolicy.canRetry(current.attemptCount, match.rule.execution.maxAttempts)
            val delay = if (canRetry) RetryPolicy.delayMs(current.attemptCount) else 0L
            val next = if (canRetry) current.copy(state = WorkflowState.RETRYING, failure = error.javaClass.simpleName, nextAttemptAt = now + delay)
            else current.complete(WorkflowState.FAILED, now, error.javaClass.simpleName)
            repository.updateExecution(next)
            audit(event.accountId, executionId, event.id, match.rule.id, "WORKFLOW_${next.state.name}", "Workflow ${next.state}", now)
            if (canRetry) now + delay else null
        }
    }

    private fun audit(accountId: String, executionId: String, eventId: String, ruleId: String, phase: String, message: String, now: Long) {
        repository.appendAudit(AuditRecord("$executionId:$phase:$now", accountId, executionId, eventId, ruleId, phase, message, now))
    }
}
