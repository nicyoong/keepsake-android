package com.keepsake.server.domain.sync

import java.time.Instant
import java.util.UUID

/** Applies a push batch. Each operation runs in its own transaction. */
class SyncService(
    private val store: SyncStore,
    private val devices: DeviceService,
    private val transactions: SyncTransactions,
    private val clock: () -> Instant = Instant::now,
) {

    fun push(ownerId: UUID, batch: SyncPushBatch): SyncBatchResult {
        SyncBatchValidator.validate(batch)
        devices.requireActive(ownerId, batch.deviceId)
        val now = clock()
        val outcomes = batch.operations.map { operation ->
            transactions.run { process(ownerId, operation, now) }
        }
        return SyncBatchResult(outcomes, now)
    }

    private fun process(ownerId: UUID, operation: SyncOperation, now: Instant): SyncOutcome {
        SyncBatchValidator.validate(operation)?.let { return reject(ownerId, operation, it, now) }
        store.processed(ownerId, operation.operationId)?.let { return it }
        if (operation.operationType != SyncOperationType.UPSERT || operation.baseVersion != 0L) {
            return reject(ownerId, operation, "This operation is not supported yet", now)
        }
        SyncPayloadValidator.validate(operation.resourceType, operation.payload)
            ?.let { return reject(ownerId, operation, it, now) }
        val created = store.create(ownerId, operation.resourceType, operation.resourceId, operation.payload, now)
            ?: return reject(ownerId, operation, "The resource id already exists", now)
        store.appendChange(ownerId, created, SyncChangeType.CREATED, now)
        return accept(ownerId, operation, created.version, now)
    }

    private fun accept(ownerId: UUID, operation: SyncOperation, version: Long, now: Instant): SyncOutcome =
        save(ownerId, operation, SyncOutcome(operation.operationId, SyncOutcomeStatus.ACCEPTED, version), now)

    private fun reject(ownerId: UUID, operation: SyncOperation, message: String, now: Instant): SyncOutcome =
        save(
            ownerId,
            operation,
            SyncOutcome(operation.operationId, SyncOutcomeStatus.VALIDATION_REJECTED, code = "SYNC_PAYLOAD_INVALID", message = message),
            now,
        )

    private fun save(ownerId: UUID, operation: SyncOperation, outcome: SyncOutcome, now: Instant): SyncOutcome {
        store.recordProcessed(ownerId, operation.operationId, outcome, now)
        return outcome
    }
}
