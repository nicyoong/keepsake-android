package com.keepsake.server.persistence.sync

import com.keepsake.server.persistence.documents.DocumentJpaEntity
import java.time.Instant
import java.time.LocalDate

/** Maps document metadata to the flat string payload used by the sync protocol. */
object DocumentSyncMapper {

    fun payload(row: DocumentJpaEntity): Map<String, String?> = mapOf(
        "clientId" to row.clientId,
        "title" to row.title,
        "originalFilename" to row.originalFilename,
        "mimeType" to row.mimeType,
        "fileSize" to row.fileSize?.toString(),
        "documentType" to row.documentType,
        "creationDate" to row.creationDate?.toString(),
        "lastModifiedAt" to row.lastModifiedAt?.toString(),
        "processingStatus" to row.processingStatus,
        "tags" to row.tags.joinToString("\n"),
    )

    fun apply(row: DocumentJpaEntity, payload: Map<String, String?>, now: Instant) {
        row.clientId = payload["clientId"]
        row.title = payload.getValue("title").orEmpty()
        row.originalFilename = payload.getValue("originalFilename").orEmpty()
        row.mimeType = payload.getValue("mimeType").orEmpty()
        row.fileSize = payload["fileSize"]?.toLongOrNull()
        row.documentType = payload.getValue("documentType").orEmpty()
        row.creationDate = payload["creationDate"]?.let(LocalDate::parse)
        row.lastModifiedAt = payload["lastModifiedAt"]?.let(Instant::parse)
        row.processingStatus = payload["processingStatus"] ?: "QUEUED"
        row.tags = payload["tags"]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
        row.updatedAt = now
    }
}
