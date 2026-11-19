package com.keepsake.core.database

import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.model.OutboxOperation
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
            ),
        )
    }
}
