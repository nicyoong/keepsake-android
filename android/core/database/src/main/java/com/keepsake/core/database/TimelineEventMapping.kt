package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventDraft
import com.keepsake.domain.timeline.EventSource
import com.keepsake.domain.timeline.EventSourceRole
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Maps stored event rows to the timeline model without losing date only semantics. */
internal fun EventEntity.toTimeline(sources: List<EventSource> = emptyList()): TimelineEvent {
    val timing = when {
        eventDate != null -> EventTiming.DateOnly(eventDate)
        startAt != null -> EventTiming.Timed(
            start = Instant.ofEpochMilli(startAt),
            end = endAt?.let(Instant::ofEpochMilli),
            zone = eventTimeZone?.let { runCatching { ZoneId.of(it) }.getOrNull() },
        )
        else -> EventTiming.Uncertain(null)
    }
    val resolved = sources.ifEmpty {
        listOfNotNull(
            documentId?.let { EventSource(it, EventSourceRole.PRIMARY, evidence = evidence()) },
        )
    }
    return TimelineEvent(
        id = id,
        title = title,
        description = description,
        category = categoryOrFallback(),
        timing = timing,
        sources = resolved,
        confidence = Confidence.entries.firstOrNull { it.name == confidence }
            ?: Confidence.UNVERIFIED,
        verification = ReviewStatus.entries.firstOrNull { it.name == verificationStatus }
            ?: ReviewStatus.MACHINE,
        userCreated = userCreated,
        completedAt = completedAt,
        dismissedAt = dismissedAt,
        reminderLeadDays = decodeLeads(reminderLeadDays),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

internal fun EventDocumentEntity.toSource() = EventSource(
    documentId = documentId,
    role = EventSourceRole.entries.firstOrNull { it.name == role } ?: EventSourceRole.SUPPORTING,
    evidence = evidence(),
)

private fun EventDocumentEntity.evidence(): Evidence? {
    val chunk = chunkId ?: return null
    val start = startOffset ?: return null
    val end = endOffset ?: return null
    val quote = evidenceText ?: return null
    return Evidence(pageNumber, chunk, start, end, quote)
}

private fun EventEntity.evidence(): Evidence? {
    val chunk = evidenceChunkId ?: return null
    val start = evidenceStart ?: return null
    val end = evidenceEnd ?: return null
    val quote = evidenceText ?: return null
    return Evidence(evidencePage, chunk, start, end, quote)
}

private fun EventEntity.categoryOrFallback(): EventCategory {
    category?.let { stored -> EventCategory.entries.firstOrNull { it.name == stored } }
        ?.let { return it }
    val type = eventType?.let { stored -> EventType.entries.firstOrNull { it.name == stored } }
    return EventCategory.from(type, null)
}

/** A user draft becomes a confirmed local event. Its first document is the primary one. */
internal fun EventDraft.toEntity(id: String, at: Long): EventEntity = EventEntity(
    id = id,
    documentId = documentIds.firstOrNull(),
    entityId = null,
    title = title,
    description = description,
    eventDate = (timing as? EventTiming.DateOnly)?.date,
    startAt = (timing as? EventTiming.Timed)?.start?.toEpochMilli(),
    location = null,
    createdAt = at,
    updatedAt = at,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
    eventType = null,
    confidence = Confidence.HIGH.name,
    verificationStatus = ReviewStatus.CONFIRMED.name,
    category = category.name,
    endAt = (timing as? EventTiming.Timed)?.end?.toEpochMilli(),
    allDay = timing.allDay,
    eventTimeZone = (timing as? EventTiming.Timed)?.zone?.id,
    userCreated = true,
    reminderLeadDays = encodeLeads(reminderLeadDays),
)

internal fun EventDraft.links(eventId: String, at: Long): List<EventDocumentEntity> =
    documentIds.distinct().mapIndexed { index, documentId ->
        EventDocumentEntity(
            eventId = eventId,
            documentId = documentId,
            role = if (index == 0) EventSourceRole.PRIMARY.name else EventSourceRole.SUPPORTING.name,
            createdAt = at,
        )
    }

internal fun TimelineEvent.links(at: Long): List<EventDocumentEntity> = sources.map { source ->
    EventDocumentEntity(
        eventId = id,
        documentId = source.documentId,
        role = source.role.name,
        pageNumber = source.evidence?.pageNumber,
        chunkId = source.evidence?.chunkId,
        startOffset = source.evidence?.start,
        endOffset = source.evidence?.end,
        evidenceText = source.evidence?.quote,
        createdAt = at,
    )
}

internal fun encodeLeads(days: Set<Int>?): String? =
    days?.sorted()?.joinToString(",")?.takeIf { it.isNotEmpty() }

internal fun decodeLeads(value: String?): Set<Int>? = value
    ?.split(',')
    ?.mapNotNull { it.trim().toIntOrNull() }
    ?.toSet()
    ?.takeIf { it.isNotEmpty() }

internal fun LocalDate?.orNull(): LocalDate? = this
