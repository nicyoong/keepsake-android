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
        if (operation.operationType == SyncOperationType.DELETE) {
            return reject(ownerId, operation, "This operation is not supported yet", now)
        }
        SyncPayloadValidator.validate(operation.resourceType, operation.payload)
            ?.let { return reject(ownerId, operation, it, now) }
        return if (operation.baseVersion == 0L) create(ownerId, operation, now) else update(ownerId, operation, now)
    }

    private fun create(ownerId: UUID, operation: SyncOperation, now: Instant): SyncOutcome {
        val created = store.create(ownerId, operation.resourceType, operation.resourceId, operation.payload, now)
            ?: return reject(ownerId, operation, "The resource id already exists", now)
        store.appendChange(ownerId, created, SyncChangeType.CREATED, now)
        return accept(ownerId, operation, created.version, now)
    }

    private fun update(ownerId: UUID, operation: SyncOperation, now: Instant): SyncOutcome {
        val current = store.find(ownerId, operation.resourceType, operation.resourceId)
            ?: return save(ownerId, operation, SyncOutcomeFactory.retry(operation, "RESOURCE_MISSING", "Pull the resource before updating it"), now)
        if (current.deleted || current.version != operation.baseVersion) {
            return save(ownerId, operation, SyncOutcomeFactory.conflict(operation, current), now)
        }
        val updated = store.update(ownerId, operation.resourceType, operation.resourceId, operation.baseVersion, operation.payload, now)
        if (updated != null) {
            store.appendChange(ownerId, updated, SyncChangeType.UPDATED, now)
            return accept(ownerId, operation, updated.version, now)
        }
        val latest = store.find(ownerId, operation.resourceType, operation.resourceId)
            ?: return save(ownerId, operation, SyncOutcomeFactory.retry(operation, "RESOURCE_MISSING", "Pull the resource before updating it"), now)
        return save(ownerId, operation, SyncOutcomeFactory.conflict(operation, latest), now)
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
