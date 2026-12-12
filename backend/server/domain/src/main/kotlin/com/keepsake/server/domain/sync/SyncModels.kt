package com.keepsake.server.domain.sync

import java.time.Instant
import java.util.UUID

/** Resources that the sync protocol can replicate. */
enum class SyncResourceType { DOCUMENT, ENTITY, EVENT, RELATIONSHIP }

enum class SyncOperationType { UPSERT, DELETE }

/** One client change. Payload values are strings so every type shares one envelope. */
data class SyncOperation(
    val operationId: String,
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val operationType: SyncOperationType,
    val baseVersion: Long,
    val payloadVersion: Int,
    val payload: Map<String, String?> = emptyMap(),
)

data class SyncPushBatch(
    val deviceId: UUID,
    val protocolVersion: Int,
    val operations: List<SyncOperation>,
)

enum class SyncOutcomeStatus {
    ACCEPTED,
    ALREADY_APPLIED,
    CONFLICT,
    VALIDATION_REJECTED,
    UNAUTHORIZED,
    RETRYABLE_FAILURE,
}

/** Both states stay available so the client can show a field level comparison. */
data class SyncConflict(
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val baseVersion: Long,
    val serverVersion: Long,
    val serverPayload: Map<String, String?>,
    val clientPayload: Map<String, String?>,
    val changedFields: Set<String>,
    val deleted: Boolean,
)

data class SyncOutcome(
    val operationId: String,
    val status: SyncOutcomeStatus,
    val resourceVersion: Long? = null,
    val conflict: SyncConflict? = null,
    val code: String? = null,
    val message: String? = null,
)

data class SyncBatchResult(
    val outcomes: List<SyncOutcome>,
    val serverTime: Instant,
)

enum class SyncChangeType { CREATED, UPDATED, DELETED }

/** One durable entry of the server feed. The full payload is the state at this change. */
data class SyncChange(
    val sequence: Long,
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val resourceVersion: Long,
    val changeType: SyncChangeType,
    val ownerId: UUID,
    val changedAt: Instant,
    val deleted: Boolean,
    val payload: Map<String, String?>,
)

data class SyncPullPage(
    val changes: List<SyncChange>,
    val nextCursor: String,
    val hasMore: Boolean,
    val latestSequence: Long,
)

data class SyncStatus(
    val latestSequence: Long,
    val serverTime: Instant,
    val lastSuccessfulSyncAt: Instant?,
)
