package com.keepsake.server.persistence.sync

import com.keepsake.server.persistence.events.EventJpaEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Keeps a date only event a date and a timed event an instant with its zone. */
object EventSyncMapper {

    fun payload(row: EventJpaEntity): Map<String, String?> = mapOf(
        "title" to row.title,
        "description" to row.description,
        "category" to row.category,
        "eventDate" to row.eventDate?.toString(),
        "startAt" to row.startAt?.toString(),
        "endAt" to row.endAt?.toString(),
        "timezone" to row.timezone,
        "allDay" to row.allDay.toString(),
        "documentId" to row.documentId?.toString(),
    )

    fun apply(row: EventJpaEntity, payload: Map<String, String?>, now: Instant) {
        row.title = payload.getValue("title").orEmpty()
        row.description = payload["description"]
        row.category = payload.getValue("category").orEmpty()
        row.eventDate = payload["eventDate"]?.let(LocalDate::parse)
        row.startAt = payload["startAt"]?.let(Instant::parse)
        row.endAt = payload["endAt"]?.let(Instant::parse)
        row.timezone = payload["timezone"]
        row.allDay = payload["allDay"]?.toBooleanStrictOrNull() ?: true
        row.documentId = payload["documentId"]?.let(UUID::fromString)
        row.updatedAt = now
    }

    fun newRow(ownerId: UUID, id: UUID, now: Instant, payload: Map<String, String?>): EventJpaEntity =
        EventJpaEntity(id = id, ownerId = ownerId, createdAt = now).also { apply(it, payload, now) }
}
