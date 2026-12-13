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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JpaSyncStoreFindTest {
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

    @Test
    fun `find returns a document snapshot`() {
        every { documents.findByIdAndOwnerId(id, owner) } returns
            DocumentJpaEntity(id = id, ownerId = owner, title = "Lease", version = 2)
        assertEquals(2L, store.find(owner, SyncResourceType.DOCUMENT, id)!!.version)
    }

    @Test
    fun `find returns an entity snapshot`() {
        every { entities.findByIdAndOwnerId(id, owner) } returns
            EntityJpaEntity(id = id, ownerId = owner, canonicalName = "Acme", version = 3)
        assertEquals("Acme", store.find(owner, SyncResourceType.ENTITY, id)!!.payload["canonicalName"])
    }

    @Test
    fun `find returns an event snapshot`() {
        every { events.findByIdAndOwnerId(id, owner) } returns
            EventJpaEntity(id = id, ownerId = owner, title = "Rent", version = 4)
        assertEquals(4L, store.find(owner, SyncResourceType.EVENT, id)!!.version)
    }

    @Test
    fun `find returns a relationship snapshot`() {
        every { relationships.findByIdAndOwnerId(id, owner) } returns
            RelationshipJpaEntity(id = id, ownerId = owner, version = 5)
        assertNull(store.find(owner, SyncResourceType.RELATIONSHIP, id)!!.payload["documentId"])
    }

    @Test
    fun `find returns null when the owner has no row`() {
        every { documents.findByIdAndOwnerId(id, owner) } returns null
        assertNull(store.find(owner, SyncResourceType.DOCUMENT, id))
    }

    @Test
    fun `dependencyExists follows live rows`() {
        every { documents.findByIdAndOwnerId(id, owner) } returns DocumentJpaEntity(id = id, ownerId = owner)
        every { entities.findByIdAndOwnerId(id, owner) } returns EntityJpaEntity(id = id, ownerId = owner, deletedAt = Instant.EPOCH)
        every { events.findByIdAndOwnerId(id, owner) } returns EventJpaEntity(id = id, ownerId = owner)
        assertTrue(store.dependencyExists(owner, SyncResourceType.DOCUMENT, id))
        assertFalse(store.dependencyExists(owner, SyncResourceType.ENTITY, id))
        assertTrue(store.dependencyExists(owner, SyncResourceType.EVENT, id))
        assertFalse(store.dependencyExists(owner, SyncResourceType.RELATIONSHIP, id))
    }
}
