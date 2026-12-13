package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import com.keepsake.server.persistence.entities.EntityJpaEntity
import com.keepsake.server.persistence.entities.EntityJpaRepository
import com.keepsake.server.persistence.events.EventJpaEntity
import com.keepsake.server.persistence.events.EventJpaRepository
import com.keepsake.server.persistence.relationships.RelationshipJpaEntity
import com.keepsake.server.persistence.relationships.RelationshipJpaRepository
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JpaSyncStoreResourceUpdateTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val entities = mockk<EntityJpaRepository>()
    private val events = mockk<EventJpaRepository>()
    private val relationships = mockk<RelationshipJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), mockk(), mockk(), SyncOutcomeCodec(mapper), mapper,
        mockk<DocumentJpaRepository>(), entities, events, relationships,
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")

    @Test
    fun `an entity update bumps its version`() {
        val row = EntityJpaEntity(id = id, ownerId = owner, version = 1)
        every { entities.findByIdAndOwnerId(id, owner) } returns row
        every { entities.save(row) } returns row
        val updated = store.update(
            owner, SyncResourceType.ENTITY, id, 1L,
            mapOf("kind" to "ORG", "canonicalName" to "Acme"), now,
        )!!
        assertEquals(2L, updated.version)
        assertEquals("acme", updated.payload["normalizedName"])
    }

    @Test
    fun `an event update bumps its version`() {
        val row = EventJpaEntity(id = id, ownerId = owner, version = 1)
        every { events.findByIdAndOwnerId(id, owner) } returns row
        every { events.save(row) } returns row
        val updated = store.update(
            owner, SyncResourceType.EVENT, id, 1L,
            mapOf("title" to "Rent", "category" to "CUSTOM"), now,
        )!!
        assertEquals(2L, updated.version)
        assertEquals("Rent", updated.payload["title"])
    }

    @Test
    fun `a relationship update bumps its version`() {
        val row = RelationshipJpaEntity(id = id, ownerId = owner, version = 1)
        every { relationships.findByIdAndOwnerId(id, owner) } returns row
        every { relationships.save(row) } returns row
        val updated = store.update(
            owner, SyncResourceType.RELATIONSHIP, id, 1L,
            mapOf(
                "sourceType" to "DOCUMENT", "sourceId" to UUID.randomUUID().toString(),
                "targetType" to "ENTITY", "targetId" to UUID.randomUUID().toString(),
                "relationshipType" to "REFERENCES",
            ),
            now,
        )!!
        assertEquals(2L, updated.version)
        assertEquals("REFERENCES", updated.payload["relationshipType"])
    }
}
