package com.keepsake.server.domain.account

import com.keepsake.server.common.PageResult
import com.keepsake.server.common.ServiceUnavailableException
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentService
import com.keepsake.server.domain.entities.EntityRecord
import com.keepsake.server.domain.entities.EntityService
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.EventService
import com.keepsake.server.domain.relationships.RelationshipRecord
import com.keepsake.server.domain.relationships.RelationshipService
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.time.Instant
import java.util.UUID

data class AccountExport(
    val exportedAt: Instant, val account: User, val documents: List<DocumentMetadata>,
    val entities: List<EntityRecord>, val events: List<EventRecord>, val relationships: List<RelationshipRecord>,
)

class AccountExportService(
    private val accounts: AccountService, private val documents: DocumentService,
    private val entities: EntityService, private val events: EventService,
    private val relationships: RelationshipService, private val audit: AuditTrail = NoopAuditTrail,
) {
    fun export(userId: UUID, now: Instant = Instant.now(), correlationId: String? = null): AccountExport {
        val export = AccountExport(
            now, accounts.profile(userId).withoutSecrets(),
            pages { documents.list(userId, it, PAGE_SIZE) }, pages { entities.list(userId, it, PAGE_SIZE) },
            pages { events.list(userId, it, PAGE_SIZE) }, pages { relationships.list(userId, it, PAGE_SIZE) },
        )
        audit.record(SecurityAuditEvent(accountId = userId, actorId = userId, action = "DATA_EXPORTED", resourceType = "ACCOUNT", resourceId = userId.toString(), correlationId = correlationId, occurredAt = now))
        return export
    }
    private fun <T> pages(load: (Int) -> PageResult<T>): List<T> {
        val items = mutableListOf<T>()
        for (page in 0 until MAX_PAGES) {
            val result = load(page)
            items += result.items
            if (!result.hasNext) return items
        }
        throw ServiceUnavailableException("EXPORT_TOO_LARGE", "The export is too large to build synchronously")
    }
    companion object { const val PAGE_SIZE = 100; const val MAX_PAGES = 100 }
}
