package com.keepsake.core.database

import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.model.OutboxOperation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSyncOutboxRepository @Inject constructor(
    private val dao: SyncOperationDao,
) : SyncOutboxRepository {

    override suspend fun enqueue(operation: OutboxOperation, payload: String?) {
        dao.enqueue(
            SyncOperationEntity(
                operation.id, operation.entityType, operation.entityId,
                operation.operationType, payload, operation.attemptCount,
                SyncOperationStatus.PENDING.name, operation.lastError,
                operation.createdAt, operation.createdAt,
                operation.syncId, operation.payloadVersion, operation.baseServerVersion,
                operation.localSequence, operation.deviceId,
            ),
        )
    }

    override fun observePending(): Flow<List<OutboxOperation>> =
        dao.observeByStatus(SyncOperationStatus.PENDING.name)
            .map { operations -> operations.map { it.toModel() } }

    override suspend fun markFailed(id: String, error: String, at: Long): Boolean =
        dao.recordAttempt(id, SyncOperationStatus.FAILED.name, error, at) > 0

    override suspend fun complete(id: String) {
        dao.remove(id)
    }
}

private fun SyncOperationEntity.toModel(): OutboxOperation = OutboxOperation(
    id = id,
    entityType = entityType,
    entityId = entityId,
    operationType = operationType,
    attemptCount = attemptCount,
    lastError = lastError,
    createdAt = createdAt,
    syncId = syncId,
    payloadVersion = payloadVersion,
    baseServerVersion = baseServerVersion,
    localSequence = localSequence,
    deviceId = deviceId,
)
