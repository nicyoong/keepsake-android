package com.keepsake.server.domain.sync

/** Builds the outcomes that carry a conflict or a retry hint. */
object SyncOutcomeFactory {

    fun conflict(operation: SyncOperation, current: ResourceSnapshot): SyncOutcome {
        val fields = (current.payload.keys + operation.payload.keys)
            .filter { current.payload[it] != operation.payload[it] }
            .toSet()
        return SyncOutcome(
            operationId = operation.operationId,
            status = SyncOutcomeStatus.CONFLICT,
            resourceVersion = current.version,
            conflict = SyncConflict(
                operation.resourceType,
                operation.resourceId,
                operation.baseVersion,
                current.version,
                current.payload,
                operation.payload,
                fields,
                current.deleted,
            ),
        )
    }

    fun retry(operation: SyncOperation, code: String, message: String): SyncOutcome =
        SyncOutcome(operation.operationId, SyncOutcomeStatus.RETRYABLE_FAILURE, code = code, message = message)
}
