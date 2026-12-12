package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import java.time.Instant
import java.util.UUID

/** Applies a push batch. Each operation runs in its own transaction. */
class SyncService(
    private val store: SyncStore,
    private val devices: DeviceService,
    private val transactions: SyncTransactions,
    private val cursorCodec: SyncCursorCodec,
    private val clock: () -> Instant = Instant::now,
) {

    fun push(ownerId: UUID, batch: SyncPushBatch): SyncBatchResult {
        SyncBatchValidator.validate(batch)
        devices.requireActive(ownerId, batch.deviceId)
        val now = clock()
        val outcomes = batch.operations.map { operation ->
            try {
                transactions.run { process(ownerId, operation, now) }
            } catch (ex: Exception) {
                SyncOutcomeFactory.retry(
                    operation, "SYNC_RETRY", "The operation could not be applied",
                )
            }
        }
        return SyncBatchResult(outcomes, now)
    }

    fun pull(ownerId: UUID, cursor: String, limit: Int = 50): SyncPullPage {
        if (limit !in 1..200) throw BadRequestException("SYNC_LIMIT_INVALID", "The page limit must be between 1 and 200")
        val after = if (cursor.isBlank()) 0L else cursorCodec.decode(cursor, ownerId)
        val latest = store.latestSequence(ownerId)
        if (after > latest) throw BadRequestException("SYNC_CURSOR_AHEAD", "The cursor is ahead of the server feed")
        val rows = store.changes(ownerId, after, limit + 1)
        val page = rows.take(limit)
        val next = page.lastOrNull()?.sequence ?: after
        return SyncPullPage(page, cursorCodec.encode(ownerId, next), rows.size > limit, latest)
    }

    fun status(ownerId: UUID): SyncStatus = SyncStatus(
        latestSequence = store.latestSequence(ownerId),
        serverTime = clock(),
        lastSuccessfulSyncAt = store.lastSuccessfulSync(ownerId),
    )

    private fun process(ownerId: UUID, operation: SyncOperation, now: Instant): SyncOutcome {
        SyncBatchValidator.validate(operation)?.let { return reject(ownerId, operation, it, now) }
        store.processed(ownerId, operation.operationId)?.let { return it }
        if (operation.operationType == SyncOperationType.DELETE) return delete(ownerId, operation, now)
        SyncPayloadValidator.validate(operation.resourceType, operation.payload)
            ?.let { return reject(ownerId, operation, it, now) }
        dependency(ownerId, operation)?.let {
            return save(ownerId, operation, SyncOutcomeFactory.retry(operation, "DEPENDENCY_MISSING", it), now)
        }
        return if (operation.baseVersion == 0L) create(ownerId, operation, now) else update(ownerId, operation, now)
    }

    private fun dependency(ownerId: UUID, operation: SyncOperation): String? {
        if (operation.resourceType == SyncResourceType.RELATIONSHIP) {
            val sourceType = SyncResourceType.valueOf(operation.payload.getValue("sourceType")!!)
            val targetType = SyncResourceType.valueOf(operation.payload.getValue("targetType")!!)
            val source = UUID.fromString(operation.payload.getValue("sourceId")!!)
            val target = UUID.fromString(operation.payload.getValue("targetId")!!)
            if (!store.dependencyExists(ownerId, sourceType, source)) return "The source endpoint is not available"
            if (!store.dependencyExists(ownerId, targetType, target)) return "The target endpoint is not available"
        }
        val document = operation.payload["documentId"]?.let { UUID.fromString(it) }
        if (document != null && !store.dependencyExists(ownerId, SyncResourceType.DOCUMENT, document)) {
            return "The document is not available"
        }
        return null
    }

    private fun delete(ownerId: UUID, operation: SyncOperation, now: Instant): SyncOutcome {
        val current = store.find(ownerId, operation.resourceType, operation.resourceId)
            ?: return save(ownerId, operation, SyncOutcome(operation.operationId, SyncOutcomeStatus.ACCEPTED), now)
        if (current.deleted) return save(ownerId, operation, SyncOutcome(operation.operationId, SyncOutcomeStatus.ACCEPTED, current.version), now)
        if (current.version != operation.baseVersion) {
            return save(ownerId, operation, SyncOutcomeFactory.conflict(operation, current), now)
        }
        val deleted = store.delete(ownerId, operation.resourceType, operation.resourceId, operation.baseVersion, now)
            ?: return save(ownerId, operation, SyncOutcomeFactory.retry(operation, "RESOURCE_CHANGED", "Try the delete again"), now)
        store.appendChange(ownerId, deleted, SyncChangeType.DELETED, now)
        return accept(ownerId, operation, deleted.version, now)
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
