package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.keepsake.server.domain.sync.SyncChange
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncResourceType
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
) {

    fun processed(ownerId: UUID, operationId: String): SyncOutcome? =
        processedRows.findById(ProcessedOperationId(ownerId, operationId)).orElse(null)
            ?.let { outcomes.decode(it.outcome) }

    fun recordProcessed(ownerId: UUID, operationId: String, outcome: SyncOutcome, now: Instant) {
        processedRows.save(
            ProcessedOperationJpaEntity(ownerId, operationId, outcomes.encode(outcome), now),
        )
    }

    fun appendChange(ownerId: UUID, snapshot: com.keepsake.server.domain.sync.ResourceSnapshot, type: SyncChangeType, now: Instant) {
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

    fun changes(ownerId: UUID, afterSequence: Long, limit: Int): List<SyncChange> =
        changeRows.findByOwnerIdAndSequenceGreaterThanOrderBySequenceAsc(
            ownerId, afterSequence, PageRequest.of(0, limit),
        ).map { it.toDomain(mapper) }

    fun latestSequence(ownerId: UUID): Long = changeRows.latestSequence(ownerId)

    fun lastSuccessfulSync(ownerId: UUID): Instant? = deviceRows.lastSyncAt(ownerId)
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
