package com.keepsake.core.database

import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.model.OutboxOperation
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Captures a committed local document change in the outbox. It must run inside the same
 * Room transaction as the change. The payload holds metadata only, never file bytes.
 */
@Singleton
class SyncChangeRecorder @Inject constructor(
    private val documents: DocumentDao,
    private val outbox: SyncOutboxRepository,
) {

    suspend fun document(id: String, operationType: String, at: Long) {
        var row = documents.byId(id) ?: return
        if (row.syncId.isNullOrBlank()) {
            val generated = UUID.randomUUID().toString()
            documents.setSyncId(id, generated)
            row = row.copy(syncId = generated)
        }
        val payload = if (operationType == "DELETE") {
            null
        } else {
            JsonObject(
                mapOf(
                    "title" to JsonPrimitive(row.title ?: row.name),
                    "originalFilename" to JsonPrimitive(row.name),
                    "mimeType" to JsonPrimitive(row.mimeType ?: "application/octet-stream"),
                    "fileSize" to JsonPrimitive(row.fileSize),
                    "documentType" to JsonPrimitive(row.type),
                    "creationDate" to JsonPrimitive(
                        Instant.ofEpochMilli(row.createdAt).atZone(ZoneOffset.UTC).toLocalDate().toString(),
                    ),
                    "lastModifiedAt" to JsonPrimitive(Instant.ofEpochMilli(at).toString()),
                    "processingStatus" to JsonPrimitive(row.state),
                ),
            ).toString()
        }
        outbox.enqueue(
            OutboxOperation(
                id = UUID.randomUUID().toString(),
                entityType = "DOCUMENT",
                entityId = id,
                operationType = operationType,
                createdAt = at,
                syncId = row.syncId!!,
                baseServerVersion = row.serverVersion,
                localSequence = at,
            ),
            payload,
        )
    }
}
