package com.keepsake.server.domain.sync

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
