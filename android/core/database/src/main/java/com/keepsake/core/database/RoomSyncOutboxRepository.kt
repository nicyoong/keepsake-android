package com.keepsake.core.database

import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.model.OutboxOperation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSyncOutboxRepository @Inject constructor(
    private val dao: SyncOperationDao,
) : SyncOutboxRepository {

    override suspend fun enqueue(operation: OutboxOperation, payload: String?) {
        val existing = dao.latestPending(operation.entityType, operation.entityId)
        if (existing != null) {
            if (existing.baseServerVersion == 0L && operation.operationType == "DELETE") {
                dao.remove(existing.id)
                return
            }
            val merged = if (operation.operationType == "DELETE") null else
                mergePayload(existing.payload, payload)
            dao.coalesce(
                existing.id, operation.operationType, merged,
                operation.baseServerVersion.takeIf { it > 0 } ?: existing.baseServerVersion,
                operation.createdAt,
            )
            return
        }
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

private fun mergePayload(old: String?, new: String?): String? {
    if (old == null) return new
    if (new == null) return old
    val left = Json.parseToJsonElement(old).jsonObject
    val right = Json.parseToJsonElement(new).jsonObject
    return JsonObject(left + right).toString()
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
