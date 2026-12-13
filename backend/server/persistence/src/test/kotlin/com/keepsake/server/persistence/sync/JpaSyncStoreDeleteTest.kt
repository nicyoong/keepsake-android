package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaEntity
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JpaSyncStoreDeleteTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val documents = mockk<DocumentJpaRepository>()
    private val entities = mockk<EntityJpaRepository>()
    private val events = mockk<EventJpaRepository>()
    private val relationships = mockk<RelationshipJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), mockk(), mockk(), SyncOutcomeCodec(mapper), mapper,
        documents, entities, events, relationships,
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")

    @Test
    fun `deleting a document marks it and bumps the version`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 1)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        every { documents.save(row) } returns row
        val deleted = store.delete(owner, SyncResourceType.DOCUMENT, id, 1L, now)!!
        assertTrue(deleted.deleted)
        assertEquals(2L, deleted.version)
    }

    @Test
    fun `a second delete is refused`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 2, deletedAt = now)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        assertNull(store.delete(owner, SyncResourceType.DOCUMENT, id, 2L, now))
    }

    @Test
    fun `deleting an entity marks it`() {
        val row = EntityJpaEntity(id = id, ownerId = owner, version = 1)
        every { entities.findByIdAndOwnerId(id, owner) } returns row
        every { entities.save(row) } returns row
        assertTrue(store.delete(owner, SyncResourceType.ENTITY, id, 1L, now)!!.deleted)
    }

    @Test
    fun `deleting an event marks it`() {
        val row = EventJpaEntity(id = id, ownerId = owner, version = 1)
        every { events.findByIdAndOwnerId(id, owner) } returns row
        every { events.save(row) } returns row
        assertTrue(store.delete(owner, SyncResourceType.EVENT, id, 1L, now)!!.deleted)
    }

    @Test
    fun `deleting a relationship marks it`() {
        val row = RelationshipJpaEntity(id = id, ownerId = owner, version = 1)
        every { relationships.findByIdAndOwnerId(id, owner) } returns row
        every { relationships.save(row) } returns row
        assertTrue(store.delete(owner, SyncResourceType.RELATIONSHIP, id, 1L, now)!!.deleted)
    }
}
