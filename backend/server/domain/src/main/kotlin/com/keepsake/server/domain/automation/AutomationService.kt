package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import java.time.ZoneId
import java.util.UUID

/** Application boundary for automation event ingestion and reliable processing. */
class AutomationService(
    internal val repository: AutomationRepository,
    private val facts: (DomainEvent, String) -> DocumentFacts? = { event, documentId -> factsFromEvent(event, documentId) },
    internal val clock: () -> Long = System::currentTimeMillis,
    internal val zone: () -> ZoneId = { ZoneId.of("UTC") },
) {
    private val runner = AutomationWorkflowRunner(repository, AutomationPlanner())
    fun publishEvent(accountId: UUID, event: DomainEvent): Boolean {
        val clean = AutomationEventValidator.validate(event, accountId.toString())
        val documentId = clean.payload["documentId"] ?: clean.aggregateId
        if (clean.aggregateType == "document" && clean.aggregateId != documentId) {
            throw BadRequestException("VALIDATION_FAILED", "documentId must match the document aggregate")
        }
        if (clean.aggregateType == "document" && !repository.documentOwned(clean.accountId, clean.aggregateId)) {
            throw BadRequestException("VALIDATION_FAILED", "documentId does not name your document")
        }
        return repository.enqueueEvent(clean)
    }
    fun processPending(limit: Int = 20): Int {
        val now = clock()
        val pending = repository.pendingEvents(now, limit)
        pending.forEach { processItem(it, now) }
        return pending.size
    }

    private fun processItem(item: PendingEvent, now: Long) {
        val event = try { AutomationEventValidator.validate(item.event) } catch (_: IllegalArgumentException) {
            val raw = item.event
            val attempts = item.attempts + 1
            val canRetry = RetryPolicy.canRetry(attempts, 3)
            repository.markEventRetry(raw.accountId, raw.id, if (canRetry) now + RetryPolicy.delayMs(attempts) else null, !canRetry, now)
            repository.appendAudit(AuditRecord("${raw.id}:EVENT_REJECTED:$attempts", raw.accountId, eventId = raw.id, phase = "EVENT_REJECTED", message = "Event was rejected", occurredAt = now))
            return
        }
        val documentId = event.payload["documentId"] ?: event.aggregateId
        val facts = facts(event, documentId)
        if (facts == null) { repository.markEventProcessed(event.accountId, event.id, now); return }
        val matches = AutomationMatcher.matches(event, facts, repository.rules(event.accountId), AutomationSchedule.today(now, zone().id))
        var retryAt: Long? = null
        for (match in matches) retryAt = listOfNotNull(retryAt, runner.run(event, match, now, zone())).minOrNull()
        if (matches.isEmpty()) repository.appendAudit(AuditRecord("${event.id}:NO_MATCH", event.accountId, eventId = event.id, phase = "NO_MATCH", message = "No active rule matched", occurredAt = now))
        if (retryAt != null) repository.markEventRetry(event.accountId, event.id, retryAt, false, now)
        else repository.markEventProcessed(event.accountId, event.id, now)
    }
    fun dispatchDueNotifications(now: Long = clock()): Int {
        var dispatched = 0
        for (accountId in repository.accountsWithDueNotifications(now)) {
            repository.notifications(accountId).filter { it.status == NotificationStatus.SCHEDULED && it.scheduledAt <= now }.forEach { item ->
                repository.saveNotification(item.dispatched(now)); dispatched++
            }
        }
        return dispatched
    }
}
