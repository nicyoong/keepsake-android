package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventSourceRole

internal fun ExtractedEvent.toEntity(
    documentId: String,
    document: DocumentCategory,
    version: Int,
    at: Long,
) = EventEntity(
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
    category = EventCategory.from(type, document).name,
    allDay = date != null,
)

/** The explicit source link for one extracted event, including its proof span. */
internal fun ExtractedEvent.toLink(eventId: String, documentId: String, at: Long) =
    EventDocumentEntity(
        eventId = eventId,
        documentId = documentId,
        role = EventSourceRole.PRIMARY.name,
        pageNumber = evidence?.pageNumber,
        chunkId = evidence?.chunkId,
        startOffset = evidence?.start,
        endOffset = evidence?.end,
        evidenceText = evidence?.quote,
        createdAt = at,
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
