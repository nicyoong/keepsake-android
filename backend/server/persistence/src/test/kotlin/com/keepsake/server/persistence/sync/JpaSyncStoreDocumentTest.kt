package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaEntity
import com.keepsake.server.persistence.entities.EntityJpaEntity
import com.keepsake.server.persistence.entities.EntityJpaRepository
import com.keepsake.server.persistence.events.EventJpaEntity
import com.keepsake.server.persistence.events.EventJpaRepository
import com.keepsake.server.persistence.relationships.RelationshipJpaEntity
import com.keepsake.server.persistence.relationships.RelationshipJpaRepository
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JpaSyncStoreDocumentTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val documents = mockk<DocumentJpaRepository>()
    private val entityRows = mockk<EntityJpaRepository>()
    private val eventRows = mockk<EventJpaRepository>()
    private val relationshipRows = mockk<RelationshipJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), mockk(), mockk(), SyncOutcomeCodec(mapper), mapper, documents,
        entityRows, eventRows, relationshipRows, mockk(),
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()

    private val payload = mapOf(
        "title" to "Lease", "originalFilename" to "lease.pdf",
        "mimeType" to "application/pdf", "documentType" to "PDF",
    )

    @Test
    fun `a create starts at version one`() {
        every { documents.existsById(id) } returns false
        every { documents.save(any()) } answers { firstArg<DocumentJpaEntity>() }
        val created = store.create(owner, SyncResourceType.DOCUMENT, id, payload, Instant.EPOCH)!!
        assertEquals(1L, created.version)
        assertEquals("Lease", created.payload["title"])
    }

    @Test
    fun `an entity create normalizes its name`() {
        every { entityRows.existsById(id) } returns false
        every { entityRows.save(any()) } answers { firstArg<EntityJpaEntity>() }
        val created = store.create(
            owner, SyncResourceType.ENTITY, id,
            mapOf("kind" to "ORG", "canonicalName" to "Acme Corp"), Instant.EPOCH,
        )!!
        assertEquals("acme corp", created.payload["normalizedName"])
        assertEquals(1L, created.version)
    }

    @Test
    fun `an event create keeps a date only value`() {
        every { eventRows.existsById(id) } returns false
        every { eventRows.save(any()) } answers { firstArg<EventJpaEntity>() }
        val created = store.create(
            owner, SyncResourceType.EVENT, id,
            mapOf("title" to "Rent", "category" to "PAYMENT_DUE", "allDay" to "true", "eventDate" to "2026-04-01"),
            Instant.EPOCH,
        )!!
        assertEquals("2026-04-01", created.payload["eventDate"])
        assertEquals(1L, created.version)
    }

    @Test
    fun `a relationship create keeps both endpoint ids`() {
        every { relationshipRows.existsById(id) } returns false
        every { relationshipRows.save(any()) } answers { firstArg<RelationshipJpaEntity>() }
        val source = UUID.randomUUID()
        val target = UUID.randomUUID()
        val created = store.create(
            owner, SyncResourceType.RELATIONSHIP, id,
            mapOf(
                "sourceType" to "DOCUMENT", "sourceId" to source.toString(),
                "targetType" to "ENTITY", "targetId" to target.toString(),
                "relationshipType" to "REFERENCES",
            ),
            Instant.EPOCH,
        )!!
        assertEquals(source.toString(), created.payload["sourceId"])
        assertEquals(1L, created.version)
    }

    @Test
    fun `the store implements the sync seam`() {
        assertTrue(store is com.keepsake.server.domain.sync.SyncStore)
    }

    @Test
    fun `a stale update is refused`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 3)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        assertNull(store.update(owner, SyncResourceType.DOCUMENT, id, 2L, payload, Instant.EPOCH))
    }
}
