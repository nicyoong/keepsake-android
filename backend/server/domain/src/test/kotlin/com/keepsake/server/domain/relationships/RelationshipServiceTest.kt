package com.keepsake.server.domain.relationships

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.entities.EntityRecord
import com.keepsake.server.domain.entities.EntityRepository
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.EventRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class RelationshipServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()
    private val stranger = UUID.randomUUID()
    private val documentId = UUID.randomUUID()
    private val entityId = UUID.randomUUID()
    private val eventId = UUID.randomUUID()

    private class FakeRelationships : RelationshipRepository {
        val rows = linkedMapOf<UUID, RelationshipRecord>()
        override fun findById(ownerId: UUID, id: UUID): RelationshipRecord? =
            rows[id]?.takeIf { it.ownerId == ownerId }

        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<RelationshipRecord> {
            val all = rows.values.filter { it.ownerId == ownerId }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }

        override fun save(relationship: RelationshipRecord): RelationshipRecord {
            rows[relationship.id] = relationship
            return relationship
        }

        override fun delete(ownerId: UUID, id: UUID): Boolean =
            rows[id]?.takeIf { it.ownerId == ownerId }?.let { rows.remove(id); true } ?: false
    }

    private class FakeDocuments(private val rows: Map<UUID, UUID>) : DocumentRepository {
        override fun findById(ownerId: UUID, id: UUID): DocumentMetadata? =
            if (rows[id] == ownerId) document(id, ownerId) else null

        override fun findByClientId(ownerId: UUID, clientId: String) = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<DocumentMetadata>(), page, size, 0)
        override fun save(document: DocumentMetadata) = document
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false

        private fun document(id: UUID, ownerId: UUID) = DocumentMetadata(
            id, ownerId, null, "Doc", "doc.pdf", "application/pdf", 1,
            DocumentType.PDF, null, null, ProcessingStatus.READY, emptyList(), Instant.EPOCH, Instant.EPOCH,
        )
    }

    private class FakeEntities(private val rows: Map<UUID, UUID>) : EntityRepository {
        override fun findById(ownerId: UUID, id: UUID): EntityRecord? =
            if (rows[id] == ownerId) entity(id, ownerId) else null

        override fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String) = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<EntityRecord>(), page, size, 0)
        override fun save(entity: EntityRecord) = entity
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false

        private fun entity(id: UUID, ownerId: UUID) = EntityRecord(
            id, ownerId, EntityKind.ORG, "Acme", "acme", emptyList(), 1f, Instant.EPOCH, Instant.EPOCH,
        )
    }

    private class FakeEvents(private val rows: Map<UUID, UUID>) : EventRepository {
        override fun findById(ownerId: UUID, id: UUID): EventRecord? =
            if (rows[id] == ownerId) event(id, ownerId) else null

        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<EventRecord>(), page, size, 0)
        override fun save(event: EventRecord) = event
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false

        private fun event(id: UUID, ownerId: UUID) = EventRecord(
            id, ownerId, null, "Event", null, EventCategory.CUSTOM,
            LocalDate.of(2026, 1, 1), null, null, null, true, Instant.EPOCH, Instant.EPOCH,
        )
    }

    private fun service() = RelationshipService(
        FakeRelationships(),
        FakeDocuments(mapOf(documentId to owner, UUID.randomUUID() to stranger)),
        FakeEntities(mapOf(entityId to owner)),
        FakeEvents(mapOf(eventId to owner)),
    )

    private fun command() = CreateRelationshipCommand(
        NodeType.DOCUMENT, documentId, NodeType.ENTITY, entityId, RelationshipType.REFERENCES, 0.7f, documentId,
    )

    @Test
    fun createKeepsDirectionAndConfidence() {
        val relationship = service().create(owner, command(), now)
        assertEquals(NodeType.DOCUMENT, relationship.sourceType)
        assertEquals(NodeType.ENTITY, relationship.targetType)
        assertEquals(RelationshipType.REFERENCES, relationship.relationshipType)
        assertEquals(0.7f, relationship.confidence)
    }

    @Test
    fun anEndpointOwnedByAnotherUserIsForbidden() {
        val foreignDocument = UUID.randomUUID()
        val svc = RelationshipService(
            FakeRelationships(),
            FakeDocuments(mapOf(foreignDocument to stranger)),
            FakeEntities(emptyMap()),
            FakeEvents(emptyMap()),
        )
        val error = assertThrows(ForbiddenException::class.java) {
            svc.create(
                owner,
                CreateRelationshipCommand(
                    NodeType.DOCUMENT, foreignDocument, NodeType.ENTITY, entityId,
                    RelationshipType.REFERENCES, 1f, null,
                ),
                now,
            )
        }
        assertEquals("RELATIONSHIP_ENDPOINT_NOT_OWNED", error.code)
    }

    @Test
    fun aMissingEndpointIsNotDisclosed() {
        assertThrows(ForbiddenException::class.java) {
            service().create(
                owner,
                CreateRelationshipCommand(
                    NodeType.DOCUMENT, documentId, NodeType.EVENT, UUID.randomUUID(),
                    RelationshipType.REFERENCES, 1f, null,
                ),
                now,
            )
        }
    }

    @Test
    fun selfLinkAndBadConfidenceAreRejected() {
        assertThrows(BadRequestException::class.java) {
            service().create(
                owner,
                CreateRelationshipCommand(
                    NodeType.ENTITY, entityId, NodeType.ENTITY, entityId,
                    RelationshipType.RELATED_TO, 1f, null,
                ),
                now,
            )
        }
        assertThrows(BadRequestException::class.java) {
            service().create(owner, command().copy(confidence = 1.5f), now)
        }
    }

    @Test
    fun anotherOwnerCannotReadOrDeleteTheRelationship() {
        val svc = service()
        val relationship = svc.create(owner, command(), now)
        assertThrows(NotFoundException::class.java) { svc.get(stranger, relationship.id) }
        assertThrows(NotFoundException::class.java) { svc.delete(stranger, relationship.id) }
    }
}
