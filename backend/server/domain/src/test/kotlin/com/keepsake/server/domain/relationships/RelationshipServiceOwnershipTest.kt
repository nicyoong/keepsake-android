package com.keepsake.server.domain.relationships

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class RelationshipServiceOwnershipTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()
    private val documentId = UUID.randomUUID()
    private val entityId = UUID.randomUUID()
    private val eventId = UUID.randomUUID()

    private class FakeRelationships : RelationshipRepository {
        val rows = linkedMapOf<UUID, RelationshipRecord>()
        override fun findById(ownerId: UUID, id: UUID): RelationshipRecord? = rows[id]?.takeIf { it.ownerId == ownerId }
        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<RelationshipRecord> {
            val all = rows.values.filter { it.ownerId == ownerId }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }
        override fun save(relationship: RelationshipRecord): RelationshipRecord { rows[relationship.id] = relationship; return relationship }
        override fun delete(ownerId: UUID, id: UUID) = rows.remove(id)?.let { true } ?: false
    }

    private class FakeDocuments(private val rows: Map<UUID, UUID>) : DocumentRepository {
        override fun findById(ownerId: UUID, id: UUID) = if (rows[id] == ownerId) document(id, ownerId) else null
        override fun findByClientId(ownerId: UUID, clientId: String) = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<DocumentMetadata>(), page, size, 0)
        override fun save(document: DocumentMetadata) = document
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false
        private fun document(id: UUID, ownerId: UUID) = DocumentMetadata(
            id, ownerId, null, "Doc", "doc.pdf", "application/pdf", 1, DocumentType.PDF, null, null,
            ProcessingStatus.READY, emptyList(), Instant.EPOCH, Instant.EPOCH,
        )
    }

    private class FakeEntities(private val rows: Map<UUID, UUID>) : EntityRepository {
        override fun findById(ownerId: UUID, id: UUID) = if (rows[id] == ownerId) entity(id, ownerId) else null
        override fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String) = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<EntityRecord>(), page, size, 0)
        override fun save(entity: EntityRecord) = entity
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false
        private fun entity(id: UUID, ownerId: UUID) = EntityRecord(
            id, ownerId, EntityKind.ORG, "Acme", "acme", emptyList(), 1f, Instant.EPOCH, Instant.EPOCH,
        )
    }

    private class FakeEvents(private val rows: Map<UUID, UUID>) : EventRepository {
        override fun findById(ownerId: UUID, id: UUID) = if (rows[id] == ownerId) event(id, ownerId) else null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<EventRecord>(), page, size, 0)
        override fun save(event: EventRecord) = event
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false
        private fun event(id: UUID, ownerId: UUID) = EventRecord(
            id, ownerId, null, "Event", null, EventCategory.CUSTOM,
            LocalDate.of(2026, 1, 1), null, null, null, true, Instant.EPOCH, Instant.EPOCH,
        )
    }

    private fun service(owned: Boolean) = RelationshipService(
        FakeRelationships(),
        FakeDocuments(mapOf(documentId to owner, UUID.randomUUID() to if (owned) owner else UUID.randomUUID())),
        FakeEntities(mapOf(entityId to owner)),
        FakeEvents(mapOf(eventId to owner)),
    )

    @Test
    fun `a self relationship is rejected before ownership checks`() {
        assertThrows(BadRequestException::class.java) {
            service(true).create(owner, CreateRelationshipCommand(
                NodeType.DOCUMENT, documentId, NodeType.DOCUMENT, documentId, RelationshipType.RELATED_TO, null, null,
            ), now)
        }
    }

    @Test
    fun `an endpoint owned by another account is rejected without disclosing which one`() {
        assertThrows(ForbiddenException::class.java) {
            service(false).create(owner, CreateRelationshipCommand(
                NodeType.DOCUMENT, UUID.randomUUID(), NodeType.ENTITY, entityId, RelationshipType.REFERENCES, null, null,
            ), now)
        }
    }

    @Test
    fun `an optional document reference must be owned`() {
        val document = UUID.randomUUID()
        val otherDocument = UUID.randomUUID()
        assertThrows(ForbiddenException::class.java) {
            service(true).create(owner, CreateRelationshipCommand(
                NodeType.ENTITY, document, NodeType.EVENT, otherDocument, RelationshipType.REFERENCES, null, document,
            ), now)
        }
    }

    @Test
    fun `pagination is bounded`() {
        assertThrows(BadRequestException::class.java) { service(true).list(owner, -1, 10) }
        assertThrows(BadRequestException::class.java) { service(true).list(owner, 0, 101) }
    }
}
