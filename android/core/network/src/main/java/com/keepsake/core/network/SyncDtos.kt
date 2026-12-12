package com.keepsake.core.network

import kotlinx.serialization.Serializable

/** Versioned sync envelope. Server timestamps are ISO 8601 and payload values are strings. */
@Serializable
data class SyncOperationDto(
    val operationId: String,
    val resourceType: String,
    val resourceId: String,
    val operationType: String,
    val baseVersion: Long,
    val payloadVersion: Int = 1,
    val payload: Map<String, String?> = emptyMap(),
)

@Serializable
data class SyncPushRequestDto(
    val deviceId: String,
    val protocolVersion: Int = 1,
    val operations: List<SyncOperationDto>,
)

@Serializable
data class SyncConflictDto(
    val resourceType: String,
    val resourceId: String,
    val baseVersion: Long,
    val serverVersion: Long,
    val serverPayload: Map<String, String?> = emptyMap(),
    val clientPayload: Map<String, String?> = emptyMap(),
    val changedFields: Set<String> = emptySet(),
    val deleted: Boolean = false,
)

@Serializable
data class SyncOutcomeDto(
    val operationId: String,
    val status: String,
    val resourceVersion: Long? = null,
    val conflict: SyncConflictDto? = null,
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class SyncPushResponseDto(val outcomes: List<SyncOutcomeDto>, val serverTime: String)

@Serializable
data class SyncChangeDto(
    val sequence: Long,
    val resourceType: String,
    val resourceId: String,
    val resourceVersion: Long,
    val changeType: String,
    val changedAt: String,
    val deleted: Boolean,
    val payload: Map<String, String?> = emptyMap(),
)

@Serializable
data class SyncPullResponseDto(
    val changes: List<SyncChangeDto>,
    val nextCursor: String,
    val hasMore: Boolean,
    val latestSequence: Long,
)

@Serializable
data class SyncStatusDto(
    val latestSequence: Long,
    val serverTime: String,
    val lastSuccessfulSyncAt: String? = null,
)

@Serializable
data class RegisterDeviceRequestDto(
    val deviceId: String,
    val name: String,
    val platform: String,
    val appVersion: String,
)

@Serializable
data class DeviceDto(
    val id: String,
    val name: String,
    val platform: String,
    val appVersion: String,
    val registeredAt: String,
    val lastSyncAt: String? = null,
    val active: Boolean,
)
