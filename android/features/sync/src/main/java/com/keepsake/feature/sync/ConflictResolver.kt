package com.keepsake.feature.sync

import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.inTransaction
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.model.OutboxOperation
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Resolution creates a new versioned operation or adopts the server row. Both paths mark
 * the conflict resolved only after the local change is queued.
 */
@Singleton
class ConflictResolver @Inject constructor(
    private val database: AppDatabase,
    private val outbox: SyncOutboxRepository,
    private val json: Json,
) {

    suspend fun keepLocal(conflictId: String, at: Long): Boolean {
        val conflict = database.syncConflictDao().byId(conflictId) ?: return false
        val document = database.documentDao().byId(conflict.resourceId) ?: return false
        database.inTransaction {
            outbox.enqueue(
                OutboxOperation(
                    id = UUID.randomUUID().toString(),
                    entityType = conflict.resourceType,
                    entityId = conflict.resourceId,
                    operationType = "UPSERT",
                    createdAt = at,
                    syncId = document.syncId.orEmpty(),
                    baseServerVersion = conflict.serverVersion,
                    localSequence = at,
                ),
                conflict.localPayload,
            )
            database.syncConflictDao().setStatus(conflictId, "RESOLVED_LOCAL")
        }
        return true
    }

    suspend fun keepServer(conflictId: String, at: Long): Boolean {
        val conflict = database.syncConflictDao().byId(conflictId) ?: return false
        val document = database.documentDao().byId(conflict.resourceId) ?: return false
        val payload = decode(conflict.serverPayload)
        database.inTransaction {
            database.documentDao().upsert(
                document.copy(
                    title = payload["title"] ?: document.title,
                    name = payload["originalFilename"] ?: document.name,
                    mimeType = payload["mimeType"] ?: document.mimeType,
                    syncStatus = SyncEngine.SYNCED,
                    serverVersion = conflict.serverVersion,
                    updatedAt = at,
                ),
            )
            database.syncConflictDao().setStatus(conflictId, "RESOLVED_SERVER")
        }
        return true
    }

    suspend fun resolveMerged(conflictId: String, mergedPayload: String, at: Long): Boolean {
        val conflict = database.syncConflictDao().byId(conflictId) ?: return false
        val document = database.documentDao().byId(conflict.resourceId) ?: return false
        val payload = decode(mergedPayload)
        database.inTransaction {
            database.documentDao().upsert(
                document.copy(
                    title = payload["title"] ?: document.title,
                    name = payload["originalFilename"] ?: document.name,
                    updatedAt = at,
                ),
            )
            outbox.enqueue(
                OutboxOperation(
                    id = UUID.randomUUID().toString(),
                    entityType = conflict.resourceType,
                    entityId = conflict.resourceId,
                    operationType = "UPSERT",
                    createdAt = at,
                    syncId = document.syncId.orEmpty(),
                    baseServerVersion = conflict.serverVersion,
                    localSequence = at,
                ),
                mergedPayload,
            )
            database.syncConflictDao().setStatus(conflictId, "RESOLVED_MERGED")
        }
        return true
    }

    private fun decode(payload: String): Map<String, String?> = runCatching {
        json.parseToJsonElement(payload).jsonObject.mapValues { (_, value) ->
            (value as? JsonPrimitive)?.contentOrNull
        }
    }.getOrDefault(emptyMap())

    fun encode(payload: Map<String, String?>): String = JsonObject(
        payload.mapValues { (_, value) -> JsonPrimitive(value) },
    ).toString()
}
