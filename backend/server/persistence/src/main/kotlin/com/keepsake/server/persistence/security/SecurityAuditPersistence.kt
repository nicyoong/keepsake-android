package com.keepsake.server.persistence.security

import com.keepsake.server.domain.security.AuditOutcome
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import com.keepsake.server.domain.security.SecurityAuditRepository
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import org.slf4j.MDC
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Component

/** Append only JDBC storage. A database trigger rejects every update and delete. */
@Component
class JdbcSecurityAuditRepository(private val jdbc: JdbcTemplate) : SecurityAuditRepository, AuditTrail {
    override fun append(event: SecurityAuditEvent) {
        jdbc.update(
            "INSERT INTO security_audit_events (id, account_id, actor_id, action, resource_type, resource_id, outcome, correlation_id, occurred_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            event.id, event.accountId, event.actorId, event.action, event.resourceType, event.resourceId,
            event.outcome.name, event.correlationId ?: MDC.get("correlationId"), Timestamp.from(event.occurredAt),
        )
    }
    override fun record(event: SecurityAuditEvent) = append(event)
    override fun findByAccount(accountId: UUID, limit: Int): List<SecurityAuditEvent> =
        jdbc.query("SELECT * FROM security_audit_events WHERE account_id = ? ORDER BY occurred_at DESC, id LIMIT ?", mapper, accountId, limit)
    fun purgeBefore(cutoff: Instant): Long =
        jdbc.queryForObject("SELECT purge_security_audit_events(?)", Long::class.java, Timestamp.from(cutoff)) ?: 0L
    private companion object {
        val mapper = RowMapper<SecurityAuditEvent> { rs, _ ->
            SecurityAuditEvent(
                id = rs.getObject("id", UUID::class.java), accountId = rs.getObject("account_id", UUID::class.java),
                actorId = rs.getObject("actor_id", UUID::class.java), action = rs.getString("action"),
                resourceType = rs.getString("resource_type"), resourceId = rs.getString("resource_id"),
                outcome = AuditOutcome.valueOf(rs.getString("outcome")), correlationId = rs.getString("correlation_id"),
                occurredAt = rs.getTimestamp("occurred_at").toInstant(),
            )
        }
    }
}
