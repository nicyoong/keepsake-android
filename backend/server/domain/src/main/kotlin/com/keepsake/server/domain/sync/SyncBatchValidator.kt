package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException

/** Batch and envelope checks that run before any operation is applied. */
object SyncBatchValidator {
    const val PROTOCOL_VERSION = 1
    const val MAX_OPERATIONS = 100

    fun validate(batch: SyncPushBatch) {
        if (batch.protocolVersion != PROTOCOL_VERSION) {
            throw BadRequestException("SYNC_PROTOCOL_UNSUPPORTED", "This protocol version is not supported")
        }
        if (batch.operations.isEmpty()) {
            throw BadRequestException("SYNC_BATCH_EMPTY", "A push batch must contain an operation")
        }
        if (batch.operations.size > MAX_OPERATIONS) {
            throw BadRequestException("SYNC_BATCH_TOO_LARGE", "A push batch is limited to $MAX_OPERATIONS operations")
        }
    }

    /** A per operation problem becomes an outcome, not a failed batch. */
    fun validate(operation: SyncOperation): String? {
        val id = operation.operationId
        if (id.isBlank()) return "operationId is required"
        if (id.length > 100) return "operationId is too long"
        if (operation.payloadVersion != 1) return "payloadVersion is not supported"
        if (operation.baseVersion < 0) return "baseVersion must not be negative"
        val needsBase = operation.operationType == SyncOperationType.UPSERT && operation.baseVersion != 0L
        if (needsBase && operation.baseVersion < 1) return "baseVersion is required"
        if (operation.operationType == SyncOperationType.DELETE && operation.baseVersion < 1) {
            return "baseVersion is required"
        }
        if (operation.operationType == SyncOperationType.UPSERT && operation.payload.isEmpty()) {
            return "payload is required for an upsert"
        }
        if (operation.payload.size > 128) return "payload has too many fields"
        if (operation.payload.values.any { (it?.length ?: 0) > 4000 }) return "a payload value is too long"
        if (operation.payload.values.sumOf { it?.length ?: 0 } > 32000) return "payload is too large"
        return null
    }
}
