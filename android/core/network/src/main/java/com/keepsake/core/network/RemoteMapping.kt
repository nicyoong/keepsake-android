package com.keepsake.core.network

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.Entity
import com.keepsake.core.model.EntityKind
import com.keepsake.core.model.IngestState
import java.time.Instant

/**
 * Maps server metadata to the local model. Local data stays authoritative: this mapping
 * only fills the fields the server owns and leaves the local hash and storage path empty.
 * It is not used by any feature path in this milestone.
 */
fun DocumentDto.toDomain(): Document = Document(
    id = id,
    contentHash = "",
    name = originalFilename,
    type = runCatching { DocType.valueOf(documentType) }.getOrDefault(DocType.PDF),
    createdAt = parseInstant(createdAt),
    state = runCatching { IngestState.valueOf(processingStatus) }.getOrDefault(IngestState.QUEUED),
    title = title,
    mimeType = mimeType,
    fileSize = fileSize ?: 0L,
    updatedAt = parseInstant(updatedAt),
    version = version,
)

fun EntityDto.toDomain(): Entity = Entity(
    id = id,
    kind = runCatching { EntityKind.valueOf(kind) }.getOrDefault(EntityKind.GENERIC),
    canonicalName = canonicalName,
    aliases = aliases,
    confidence = confidence,
    createdAt = parseInstant(createdAt),
)

internal fun parseInstant(value: String): Long =
    runCatching { Instant.parse(value).toEpochMilli() }.getOrDefault(0L)
