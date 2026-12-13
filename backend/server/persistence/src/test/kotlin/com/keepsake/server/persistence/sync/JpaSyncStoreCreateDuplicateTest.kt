package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import com.keepsake.server.persistence.entities.EntityJpaRepository
import com.keepsake.server.persistence.events.EventJpaRepository
import com.keepsake.server.persistence.relationships.RelationshipJpaRepository
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaSyncStoreCreateDuplicateTest {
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
    private val now = Instant.EPOCH

    @Test
    fun `a create refuses an existing document`() {
        every { documents.existsById(id) } returns true
        assertNull(store.create(owner, SyncResourceType.DOCUMENT, id, emptyMap(), now))
    }

    @Test
    fun `a create refuses an existing entity`() {
        every { entities.existsById(id) } returns true
        assertNull(store.create(owner, SyncResourceType.ENTITY, id, emptyMap(), now))
    }

    @Test
    fun `a create refuses an existing event`() {
        every { events.existsById(id) } returns true
        assertNull(store.create(owner, SyncResourceType.EVENT, id, emptyMap(), now))
    }

    @Test
    fun `a create refuses an existing relationship`() {
        every { relationships.existsById(id) } returns true
        assertNull(store.create(owner, SyncResourceType.RELATIONSHIP, id, emptyMap(), now))
    }
}
