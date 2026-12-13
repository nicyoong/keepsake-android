package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaEntity
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import com.keepsake.server.persistence.entities.EntityJpaRepository
import com.keepsake.server.persistence.events.EventJpaRepository
import com.keepsake.server.persistence.relationships.RelationshipJpaRepository
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaSyncStoreDocumentUpdateTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val documents = mockk<DocumentJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), mockk(), mockk(), SyncOutcomeCodec(mapper), mapper, documents,
        mockk<EntityJpaRepository>(), mockk<EventJpaRepository>(), mockk<RelationshipJpaRepository>(),
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val payload = mapOf(
        "title" to "Lease", "originalFilename" to "lease.pdf",
        "mimeType" to "application/pdf", "documentType" to "PDF",
    )

    @Test
    fun `an update replaces the payload and bumps the version`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 2)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        every { documents.save(row) } returns row
        val updated = store.update(owner, SyncResourceType.DOCUMENT, id, 2L, payload, Instant.EPOCH)!!
        assertEquals(3L, updated.version)
        assertEquals("Lease", updated.payload["title"])
    }

    @Test
    fun `an update with a stale version is refused`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 2)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        assertNull(store.update(owner, SyncResourceType.DOCUMENT, id, 1L, payload, Instant.EPOCH))
    }

    @Test
    fun `an update of a deleted row is refused`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 2, deletedAt = Instant.EPOCH)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        assertNull(store.update(owner, SyncResourceType.DOCUMENT, id, 2L, payload, Instant.EPOCH))
    }

    @Test
    fun `an update of a missing row is refused`() {
        every { documents.findByIdAndOwnerId(id, owner) } returns null
        assertNull(store.update(owner, SyncResourceType.DOCUMENT, id, 2L, payload, Instant.EPOCH))
    }
}
