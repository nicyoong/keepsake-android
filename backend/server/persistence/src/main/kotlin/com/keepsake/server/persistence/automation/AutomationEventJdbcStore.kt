package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.DomainEvent
import com.keepsake.server.domain.automation.EventType
import com.keepsake.server.domain.automation.PendingEvent
import java.util.UUID
import kotlinx.serialization.encodeToString
import org.springframework.jdbc.core.JdbcTemplate

class AutomationEventJdbcStore(private val jdbc: JdbcTemplate) {
    fun enqueueEvent(event: DomainEvent): Boolean = jdbc.update(
        """INSERT INTO automation_events
            (id, owner_id, event_type, aggregate_type, aggregate_id, occurred_at, payload_json)
            VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING""",
        event.id, UUID.fromString(event.accountId), event.type.name, event.aggregateType,
        event.aggregateId, event.occurredAt.ts(), AutomationJson.encodeToString(event),
    ) > 0

    fun pendingEvents(now: Long, limit: Int): List<PendingEvent> = jdbc.query(
        """SELECT event_type, aggregate_id, occurred_at, payload_json, attempts
            FROM automation_events WHERE processed_at IS NULL AND dead_letter = FALSE
            AND (next_attempt_at IS NULL OR next_attempt_at <= ?)
            ORDER BY occurred_at, id LIMIT ?""",
        { rs, _ ->
            val event = AutomationJson.decodeFromString<DomainEvent>(rs.getString("payload_json"))
            PendingEvent(event.copy(type = EventType.valueOf(rs.getString("event_type")),
                aggregateId = rs.getString("aggregate_id"), occurredAt = rs.getTimestamp("occurred_at").ms()),
                rs.getInt("attempts"))
        }, now.ts(), limit,
    )

    fun markEventProcessed(accountId: String, eventId: String, now: Long): Boolean = jdbc.update(
        "UPDATE automation_events SET processed_at = ? WHERE id = ? AND owner_id = ?",
        now.ts(), eventId, UUID.fromString(accountId),
    ) > 0

    fun markEventRetry(accountId: String, eventId: String, nextAttemptAt: Long?, deadLetter: Boolean, now: Long): Boolean = jdbc.update(
        "UPDATE automation_events SET attempts = attempts + 1, next_attempt_at = ?, dead_letter = ? WHERE id = ? AND owner_id = ? AND processed_at IS NULL",
        nextAttemptAt?.ts(), deadLetter, eventId, UUID.fromString(accountId),
    ) > 0

    fun documentOwned(accountId: String, documentId: String): Boolean {
        val owner = runCatching { UUID.fromString(accountId) }.getOrNull() ?: return false
        val document = runCatching { UUID.fromString(documentId) }.getOrNull() ?: return false
        val count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM documents WHERE id = ? AND owner_id = ? AND deleted_at IS NULL",
            Long::class.java, document, owner,
        ) ?: 0L
        return count > 0
    }

    fun accountsWithDueNotifications(now: Long): List<String> = jdbc.query(
        "SELECT DISTINCT owner_id::text AS owner_id FROM automation_notifications WHERE status = ? AND scheduled_at <= ?",
        { rs, _ -> rs.getString("owner_id") }, "SCHEDULED", now.ts(),
    )
}
