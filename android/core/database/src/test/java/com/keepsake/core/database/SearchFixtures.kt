package com.keepsake.core.database

internal fun field(
    documentId: String,
    name: String,
    value: String,
    id: String = "$documentId:$name",
) = ExtractedFieldEntity(
    id = id,
    documentId = documentId,
    fieldName = name,
    label = name.replaceFirstChar { it.uppercase() },
    sequence = 1,
    value = value,
    normalizedValue = value.lowercase(),
    currency = null,
    confidence = "HIGH",
    method = "RULE",
    status = "MACHINE",
    pageNumber = 1,
    chunkId = null,
    startOffset = null,
    endOffset = null,
    evidenceText = null,
    extractionVersion = 1,
    createdAt = 1_000L,
    updatedAt = 1_000L,
)

internal fun entity(id: String, type: String, name: String) = EntityRecord(
    id = id,
    entityType = type,
    normalizedName = name.lowercase(),
    canonicalName = name,
    aliases = "[]",
    confidence = 1f,
    metadata = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)

internal fun event(documentId: String, title: String, id: String = "$documentId:event") = EventEntity(
    id = id,
    documentId = documentId,
    entityId = null,
    title = title,
    description = null,
    eventDate = null,
    startAt = null,
    location = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)
