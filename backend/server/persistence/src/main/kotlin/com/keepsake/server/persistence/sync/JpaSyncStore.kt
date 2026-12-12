package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.keepsake.server.domain.sync.SyncChange
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.ResourceSnapshot
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.domain.sync.SyncStore
import com.keepsake.server.persistence.entities.EntityJpaEntity
import com.keepsake.server.persistence.entities.EntityJpaRepository
import com.keepsake.server.persistence.documents.DocumentJpaEntity
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import com.keepsake.server.persistence.events.EventJpaEntity
import com.keepsake.server.persistence.events.EventJpaRepository
import com.keepsake.server.persistence.relationships.RelationshipJpaEntity
import com.keepsake.server.persistence.relationships.RelationshipJpaRepository
import jakarta.persistence.EntityManager
import java.time.Instant
import java.util.UUID
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component

/** Durable feed and idempotency storage. Resource writes are added by the same store. */
@Component
class JpaSyncStore(
    private val processedRows: ProcessedOperationJpaRepository,
    private val changeRows: ChangeLogJpaRepository,
    private val deviceRows: DeviceJpaRepository,
    private val outcomes: SyncOutcomeCodec,
    private val mapper: ObjectMapper,
    private val documents: DocumentJpaRepository,
    private val entities: EntityJpaRepository,
    private val events: EventJpaRepository,
    private val relationships: RelationshipJpaRepository,
    private val em: EntityManager,
) : SyncStore {

    override fun find(ownerId: UUID, type: SyncResourceType, id: UUID): ResourceSnapshot? = when (type) {
        SyncResourceType.DOCUMENT -> documents.findByIdAndOwnerId(id, ownerId)?.let {
            ResourceSnapshot(type, id, it.version, it.deletedAt != null, DocumentSyncMapper.payload(it))
        }
        SyncResourceType.ENTITY -> entities.findByIdAndOwnerId(id, ownerId)?.let {
            ResourceSnapshot(type, id, it.version, it.deletedAt != null, EntitySyncMapper.payload(it))
        }
        SyncResourceType.EVENT -> events.findByIdAndOwnerId(id, ownerId)?.let {
            ResourceSnapshot(type, id, it.version, it.deletedAt != null, EventSyncMapper.payload(it))
        }
        SyncResourceType.RELATIONSHIP -> relationships.findByIdAndOwnerId(id, ownerId)?.let {
            ResourceSnapshot(type, id, it.version, it.deletedAt != null, RelationshipSyncMapper.payload(it))
        }
        else -> null
    }

    override fun create(ownerId: UUID, type: SyncResourceType, id: UUID, payload: Map<String, String?>, now: Instant): ResourceSnapshot? {
        if (type == SyncResourceType.DOCUMENT) {
            if (documents.existsById(id)) return null
            val row = DocumentJpaEntity(id = id, ownerId = ownerId, createdAt = now, version = 1)
            DocumentSyncMapper.apply(row, payload, now)
            return documents.save(row).let { ResourceSnapshot(type, id, it.version, false, DocumentSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.ENTITY) {
            if (entities.existsById(id)) return null
            val row = EntitySyncMapper.newRow(ownerId, id, now, payload)
            row.version = 1
            return entities.save(row).let { ResourceSnapshot(type, id, it.version, false, EntitySyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.EVENT) {
            if (events.existsById(id)) return null
            val row = EventSyncMapper.newRow(ownerId, id, now, payload)
            row.version = 1
            return events.save(row).let { ResourceSnapshot(type, id, it.version, false, EventSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.RELATIONSHIP) {
            if (relationships.existsById(id)) return null
            val row = RelationshipSyncMapper.newRow(ownerId, id, now, payload)
            row.version = 1
            return relationships.save(row).let { ResourceSnapshot(type, id, it.version, false, RelationshipSyncMapper.payload(it)) }
        }
        return null
    }

    override fun update(ownerId: UUID, type: SyncResourceType, id: UUID, expected: Long, payload: Map<String, String?>, now: Instant): ResourceSnapshot? {
        if (type == SyncResourceType.DOCUMENT) {
            val row = documents.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            DocumentSyncMapper.apply(row, payload, now)
            row.version = expected + 1
            return documents.save(row).let { ResourceSnapshot(type, id, it.version, false, DocumentSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.ENTITY) {
            val row = entities.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            EntitySyncMapper.apply(row, payload, now)
            row.version = expected + 1
            return entities.save(row).let { ResourceSnapshot(type, id, it.version, false, EntitySyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.EVENT) {
            val row = events.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            EventSyncMapper.apply(row, payload, now)
            row.version = expected + 1
            return events.save(row).let { ResourceSnapshot(type, id, it.version, false, EventSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.RELATIONSHIP) {
            val row = relationships.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            RelationshipSyncMapper.apply(row, payload, now)
            row.version = expected + 1
            return relationships.save(row).let { ResourceSnapshot(type, id, it.version, false, RelationshipSyncMapper.payload(it)) }
        }
        return null
    }

    override fun delete(ownerId: UUID, type: SyncResourceType, id: UUID, expected: Long, now: Instant): ResourceSnapshot? {
        if (type == SyncResourceType.DOCUMENT) {
            val row = documents.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            row.deletedAt = now
            row.updatedAt = now
            row.version = expected + 1
            return documents.save(row).let { ResourceSnapshot(type, id, it.version, true, DocumentSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.ENTITY) {
            val row = entities.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            row.deletedAt = now
            row.updatedAt = now
            row.version = expected + 1
            return entities.save(row).let { ResourceSnapshot(type, id, it.version, true, EntitySyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.EVENT) {
            val row = events.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            row.deletedAt = now
            row.updatedAt = now
            row.version = expected + 1
            return events.save(row).let { ResourceSnapshot(type, id, it.version, true, EventSyncMapper.payload(it)) }
        }
        if (type == SyncResourceType.RELATIONSHIP) {
            val row = relationships.findByIdAndOwnerId(id, ownerId) ?: return null
            if (row.deletedAt != null || row.version != expected) return null
            row.deletedAt = now
            row.updatedAt = now
            row.version = expected + 1
            return relationships.save(row).let { ResourceSnapshot(type, id, it.version, true, RelationshipSyncMapper.payload(it)) }
        }
        return null
    }

    override fun dependencyExists(ownerId: UUID, type: SyncResourceType, id: UUID): Boolean = when (type) {
        SyncResourceType.DOCUMENT -> documents.findByIdAndOwnerId(id, ownerId)?.deletedAt == null
        SyncResourceType.ENTITY -> entities.findByIdAndOwnerId(id, ownerId)?.deletedAt == null
        SyncResourceType.EVENT -> events.findByIdAndOwnerId(id, ownerId)?.deletedAt == null
        else -> false
    }

    override fun processed(ownerId: UUID, operationId: String): SyncOutcome? =
        processedRows.findById(ProcessedOperationId(ownerId, operationId)).orElse(null)
            ?.let { outcomes.decode(it.outcome) }

    override fun recordProcessed(ownerId: UUID, operationId: String, outcome: SyncOutcome, now: Instant) {
        processedRows.save(
            ProcessedOperationJpaEntity(ownerId, operationId, outcomes.encode(outcome), now),
        )
    }

    override fun appendChange(ownerId: UUID, snapshot: ResourceSnapshot, type: SyncChangeType, now: Instant) {
        changeRows.save(
            ChangeLogJpaEntity(
                ownerId = ownerId,
                resourceType = snapshot.resourceType.name,
                resourceId = snapshot.resourceId,
                resourceVersion = snapshot.version,
                changeType = type.name,
                changedAt = now,
                deleted = snapshot.deleted,
                payload = mapper.writeValueAsString(snapshot.payload),
            ),
        )
    }

    override fun changes(ownerId: UUID, afterSequence: Long, limit: Int): List<SyncChange> =
        changeRows.findByOwnerIdAndSequenceGreaterThanOrderBySequenceAsc(
            ownerId, afterSequence, PageRequest.of(0, limit),
        ).map { it.toDomain(mapper) }

    override fun latestSequence(ownerId: UUID): Long = changeRows.latestSequence(ownerId)

    override fun lastSuccessfulSync(ownerId: UUID): Instant? = deviceRows.lastSyncAt(ownerId)
}

internal fun ChangeLogJpaEntity.toDomain(mapper: ObjectMapper): SyncChange = SyncChange(
    sequence = sequence,
    resourceType = SyncResourceType.valueOf(resourceType),
    resourceId = resourceId,
    resourceVersion = resourceVersion,
    changeType = SyncChangeType.valueOf(changeType),
    ownerId = ownerId,
    changedAt = changedAt,
    deleted = deleted,
    payload = mapper.readValue(payload, object : TypeReference<Map<String, String?>>() {}),
)
