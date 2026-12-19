package com.keepsake.server.domain.security

import java.time.Instant
import java.util.UUID

enum class AuditOutcome { SUCCESS, FAILURE, DENIED }

/** One append only security event. It never stores content, passwords, tokens or keys. */
data class SecurityAuditEvent(
    val id: UUID = UUID.randomUUID(), val accountId: UUID? = null, val actorId: UUID? = null,
    val action: String, val resourceType: String, val resourceId: String? = null,
    val outcome: AuditOutcome = AuditOutcome.SUCCESS, val correlationId: String? = null,
    val occurredAt: Instant = Instant.now(),
)

interface SecurityAuditRepository {
    fun append(event: SecurityAuditEvent)
    fun findByAccount(accountId: UUID, limit: Int = 100): List<SecurityAuditEvent>
}

/** The write seam used by domain and security services. */
interface AuditTrail { fun record(event: SecurityAuditEvent) }

object NoopAuditTrail : AuditTrail { override fun record(event: SecurityAuditEvent) = Unit }
