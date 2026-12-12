package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.SyncOperation
import com.keepsake.server.domain.sync.SyncOperationType
import com.keepsake.server.domain.sync.SyncPushBatch
import com.keepsake.server.domain.sync.SyncResourceType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import java.util.UUID

data class SyncOperationRequest(
    @field:NotBlank @field:Size(max = 100) val operationId: String,
    @field:NotNull val resourceType: SyncResourceType,
    @field:NotNull val resourceId: UUID,
    @field:NotNull val operationType: SyncOperationType,
    @field:PositiveOrZero val baseVersion: Long,
    val payloadVersion: Int = 1,
    @field:Size(max = 128) val payload: Map<String, String?> = emptyMap(),
) {
    fun toDomain() = SyncOperation(
        operationId = operationId,
        resourceType = resourceType,
        resourceId = resourceId,
        operationType = operationType,
        baseVersion = baseVersion,
        payloadVersion = payloadVersion,
        payload = payload,
    )
}

data class SyncPushRequest(
    @field:NotNull val deviceId: UUID,
    val protocolVersion: Int = 1,
    @field:NotEmpty @field:Size(max = 100) val operations: List<SyncOperationRequest>,
) {
    fun toDomain() = SyncPushBatch(deviceId, protocolVersion, operations.map { it.toDomain() })
}
