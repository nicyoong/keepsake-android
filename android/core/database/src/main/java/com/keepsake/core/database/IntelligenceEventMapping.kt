package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ReviewStatus

internal fun ExtractedEvent.toEntity(documentId: String, version: Int, at: Long) = EventEntity(
    id = id,
    documentId = documentId,
    entityId = null,
    title = title,
    description = evidence?.quote,
    eventDate = date,
    startAt = startAt,
    location = null,
    createdAt = at,
    updatedAt = at,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
    eventType = type.name,
    confidence = confidence.name,
    verificationStatus = ReviewStatus.MACHINE.name,
    evidencePage = evidence?.pageNumber,
    evidenceChunkId = evidence?.chunkId,
    evidenceStart = evidence?.start,
    evidenceEnd = evidence?.end,
    evidenceText = evidence?.quote,
    extractionVersion = version,
)

internal fun EventEntity.toDomain() = ExtractedEvent(
    id = id,
    type = EventType.entries.firstOrNull { it.name == eventType } ?: EventType.DOCUMENT_DATE,
    date = eventDate,
    startAt = startAt,
    title = title,
    confidence = Confidence.entries.firstOrNull { it.name == confidence } ?: Confidence.UNVERIFIED,
    status = ReviewStatus.entries.firstOrNull { it.name == verificationStatus }
        ?: ReviewStatus.MACHINE,
    evidence = evidence(),
)

private fun EventEntity.evidence(): Evidence? {
    val chunk = evidenceChunkId ?: return null
    val start = evidenceStart ?: return null
    val end = evidenceEnd ?: return null
    val quote = evidenceText ?: return null
    return Evidence(evidencePage, chunk, start, end, quote)
}
