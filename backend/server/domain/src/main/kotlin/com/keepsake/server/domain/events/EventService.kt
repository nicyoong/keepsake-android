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
