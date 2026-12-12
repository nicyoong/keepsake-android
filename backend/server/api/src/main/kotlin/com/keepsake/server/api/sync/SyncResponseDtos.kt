package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.SyncBatchResult
import com.keepsake.server.domain.sync.SyncChange
import com.keepsake.server.domain.sync.SyncConflict
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncOutcomeStatus
import com.keepsake.server.domain.sync.SyncPullPage
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.domain.sync.SyncStatus
import java.time.Instant
import java.util.UUID

data class SyncConflictResponse(
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val baseVersion: Long,
    val serverVersion: Long,
    val serverPayload: Map<String, String?>,
    val clientPayload: Map<String, String?>,
    val changedFields: Set<String>,
    val deleted: Boolean,
)

data class SyncOutcomeResponse(
    val operationId: String,
    val status: SyncOutcomeStatus,
    val resourceVersion: Long? = null,
    val conflict: SyncConflictResponse? = null,
    val code: String? = null,
    val message: String? = null,
)

data class SyncPushResponse(val outcomes: List<SyncOutcomeResponse>, val serverTime: Instant)

data class SyncChangeResponse(
    val sequence: Long,
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val resourceVersion: Long,
    val changeType: String,
    val changedAt: Instant,
    val deleted: Boolean,
    val payload: Map<String, String?>,
)

data class SyncPullResponse(
    val changes: List<SyncChangeResponse>,
    val nextCursor: String,
    val hasMore: Boolean,
    val latestSequence: Long,
)

data class SyncStatusResponse(
    val latestSequence: Long,
    val serverTime: Instant,
    val lastSuccessfulSyncAt: Instant?,
)

fun SyncBatchResult.toResponse() = SyncPushResponse(outcomes.map { it.toResponse() }, serverTime)

fun SyncOutcome.toResponse() = SyncOutcomeResponse(
    operationId, status, resourceVersion, conflict?.toResponse(), code, message,
)

fun SyncConflict.toResponse() = SyncConflictResponse(
    resourceType, resourceId, baseVersion, serverVersion, serverPayload, clientPayload, changedFields, deleted,
)

fun SyncPullPage.toResponse() = SyncPullResponse(
    changes.map { it.toResponse() }, nextCursor, hasMore, latestSequence,
)

fun SyncChange.toResponse() = SyncChangeResponse(
    sequence, resourceType, resourceId, resourceVersion, changeType.name, changedAt, deleted, payload,
)

fun SyncStatus.toResponse() = SyncStatusResponse(latestSequence, serverTime, lastSuccessfulSyncAt)
