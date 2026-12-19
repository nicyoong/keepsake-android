package com.keepsake.server.domain.account

import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentService
import com.keepsake.server.domain.entities.EntityService
import com.keepsake.server.domain.events.EventService
import com.keepsake.server.domain.relationships.RelationshipService
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import io.mockk.*
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AccountExportServiceTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val user = User(UUID.randomUUID(), "a@b.com", "a@b.com", "secret-hash", "A", AccountStatus.ACTIVE, now, now)
    @Test
    fun exportCollectsAllPagesAndAuditsWithoutThePasswordHash() {
        val accounts = mockk<AccountService>(); val documents = mockk<DocumentService>()
        val entities = mockk<EntityService>(); val events = mockk<EventService>(); val relationships = mockk<RelationshipService>()
        every { accounts.profile(user.id) } returns user
        every { documents.list(user.id, 0, 100) } returns PageResult(emptyList(), 0, 100, 150)
        every { documents.list(user.id, 1, 100) } returns PageResult(emptyList(), 1, 100, 150)
        every { entities.list(any(), any(), any()) } returns PageResult(emptyList(), 0, 100, 0)
        every { events.list(any(), any(), any()) } returns PageResult(emptyList(), 0, 100, 0)
        every { relationships.list(any(), any(), any()) } returns PageResult(emptyList(), 0, 100, 0)
        val seen = mutableListOf<SecurityAuditEvent>()
        val audit = object : AuditTrail { override fun record(event: SecurityAuditEvent) { seen += event } }
        val service = AccountExportService(accounts, documents, entities, events, relationships, audit)
        val export = service.export(user.id, now, "corr-1")
        assertEquals("", export.account.passwordHash)
        assertEquals("DATA_EXPORTED", seen.single().action); assertEquals("corr-1", seen.single().correlationId)
        verify(exactly = 1) { documents.list(user.id, 1, 100) }
    }
}
