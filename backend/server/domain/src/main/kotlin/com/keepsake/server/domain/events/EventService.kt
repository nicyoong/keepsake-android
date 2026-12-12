package com.keepsake.server.domain.events

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class CreateEventCommand(
    val title: String,
    val description: String?,
    val category: EventCategory,
    val eventDate: LocalDate?,
    val startAt: Instant?,
    val endAt: Instant?,
    val timezone: String?,
    val allDay: Boolean,
    val documentId: UUID?,
)

data class UpdateEventCommand(
    val title: String?,
    val description: String?,
    val category: EventCategory?,
    val eventDate: LocalDate?,
    val startAt: Instant?,
    val endAt: Instant?,
    val timezone: String?,
    val allDay: Boolean?,
    val documentId: UUID?,
)

class EventService(
    private val events: EventRepository,
    private val documents: DocumentRepository,
) {

    fun create(ownerId: UUID, command: CreateEventCommand, now: Instant = Instant.now()): EventRecord {
        val shape = validateShape(
            allDay = command.allDay,
            eventDate = command.eventDate,
            startAt = command.startAt,
            endAt = command.endAt,
            timezone = command.timezone,
        )
        val documentId = command.documentId?.also { requireOwnedDocument(ownerId, it) }
        val event = EventRecord(
            id = UUID.randomUUID(),
            ownerId = ownerId,
            documentId = documentId,
            title = requireText(command.title, "title", 300),
            description = command.description?.trim()?.takeIf { it.isNotEmpty() },
            category = command.category,
            eventDate = shape.eventDate,
            startAt = shape.startAt,
            endAt = shape.endAt,
            timezone = shape.timezone,
            allDay = shape.allDay,
            createdAt = now,
            updatedAt = now,
        )
        return events.save(event)
    }

    fun get(ownerId: UUID, id: UUID): EventRecord =
        events.findById(ownerId, id) ?: throw NotFoundException("EVENT_NOT_FOUND", "Event not found")

    fun list(ownerId: UUID, page: Int, size: Int): PageResult<EventRecord> {
        requirePage(page, size)
        return events.findAll(ownerId, page, size)
    }

    fun update(
        ownerId: UUID,
        id: UUID,
        command: UpdateEventCommand,
        now: Instant = Instant.now(),
    ): EventRecord {
        val current = get(ownerId, id)
        val shape = validateShape(
            allDay = command.allDay ?: current.allDay,
            eventDate = command.eventDate ?: current.eventDate,
            startAt = command.startAt ?: current.startAt,
            endAt = command.endAt ?: current.endAt,
            timezone = command.timezone ?: current.timezone,
        )
        val documentId = command.documentId?.also { requireOwnedDocument(ownerId, it) } ?: current.documentId
        val updated = current.copy(
            title = command.title?.let { requireText(it, "title", 300) } ?: current.title,
            description = command.description?.trim()?.takeIf { it.isNotEmpty() } ?: current.description,
            category = command.category ?: current.category,
            eventDate = shape.eventDate,
            startAt = shape.startAt,
            endAt = shape.endAt,
            timezone = shape.timezone,
            allDay = shape.allDay,
            documentId = documentId,
            updatedAt = now,
            version = current.version + 1,
        )
        return events.save(updated)
    }

    fun delete(ownerId: UUID, id: UUID, now: Instant = Instant.now()): Boolean {
        get(ownerId, id)
        return events.softDelete(ownerId, id, now)
    }

    private data class Shape(
        val eventDate: LocalDate?,
        val startAt: Instant?,
        val endAt: Instant?,
        val timezone: String?,
        val allDay: Boolean,
    )

    /**
     * A date-only event keeps a civil date and no instant. A timed event keeps an
     * instant and a valid zone. Mixing the two shapes is rejected instead of guessed.
     */
    private fun validateShape(
        allDay: Boolean,
        eventDate: LocalDate?,
        startAt: Instant?,
        endAt: Instant?,
        timezone: String?,
    ): Shape {
        if (allDay) {
            if (eventDate == null) {
                throw BadRequestException("VALIDATION_FAILED", "A date-only event needs eventDate")
            }
            if (startAt != null || endAt != null) {
                throw BadRequestException("VALIDATION_FAILED", "A date-only event must not have an instant")
            }
            return Shape(eventDate, null, null, null, true)
        }
        if (startAt == null) {
            throw BadRequestException("VALIDATION_FAILED", "A timed event needs startAt")
        }
        val zone: String = if (timezone == null) {
            "UTC"
        } else {
            try {
                ZoneId.of(timezone).id
            } catch (_: Exception) {
                throw BadRequestException("VALIDATION_FAILED", "timezone is not a valid zone id")
            }
        }
        if (endAt != null && !endAt.isAfter(startAt)) {
            throw BadRequestException("VALIDATION_FAILED", "endAt must be after startAt")
        }
        return Shape(eventDate, startAt, endAt, zone, false)
    }

    private fun requireOwnedDocument(ownerId: UUID, documentId: UUID) {
        documents.findById(ownerId, documentId)
            ?: throw BadRequestException("VALIDATION_FAILED", "documentId does not name your document")
    }

    private fun requireText(value: String, field: String, max: Int): String {
        val clean = value.trim()
        if (clean.isEmpty()) throw BadRequestException("VALIDATION_FAILED", "$field must not be blank")
        if (clean.length > max) {
            throw BadRequestException("VALIDATION_FAILED", "$field must be at most $max characters")
        }
        return clean
    }

    private fun requirePage(page: Int, size: Int) {
        if (page < 0) throw BadRequestException("VALIDATION_FAILED", "Page must not be negative")
        if (size !in 1..100) throw BadRequestException("VALIDATION_FAILED", "Size must be between 1 and 100")
    }
}
