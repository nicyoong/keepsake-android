package com.keepsake.server.api.events

import com.keepsake.server.domain.events.CreateEventCommand
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.UpdateEventCommand
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * [eventDate] is a civil date for a date-only event and [startAt] is an instant for a
 * timed event. The service rejects a request that mixes the two shapes.
 */
data class CreateEventRequest(
    @field:NotBlank @field:Size(max = 300) val title: String,
    @field:Size(max = 2000) val description: String? = null,
    val category: EventCategory = EventCategory.CUSTOM,
    val eventDate: LocalDate? = null,
    val startAt: Instant? = null,
    val endAt: Instant? = null,
    @field:Size(max = 64) val timezone: String? = null,
    val allDay: Boolean = true,
    val documentId: UUID? = null,
) {
    fun toCommand() = CreateEventCommand(
        title = title,
        description = description,
        category = category,
        eventDate = eventDate,
        startAt = startAt,
        endAt = endAt,
        timezone = timezone,
        allDay = allDay,
        documentId = documentId,
    )
}

data class UpdateEventRequest(
    @field:Size(max = 300) val title: String? = null,
    @field:Size(max = 2000) val description: String? = null,
    val category: EventCategory? = null,
    val eventDate: LocalDate? = null,
