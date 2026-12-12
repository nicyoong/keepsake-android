package com.keepsake.server.api.events

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.EventService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class EventControllerTest {

    private val events = mockk<EventService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val dateOnly = EventRecord(
        id = id,
        ownerId = owner,
        documentId = null,
        title = "Policy renewal",
        description = null,
        category = EventCategory.POLICY_RENEWAL,
        eventDate = LocalDate.of(2026, 3, 1),
        startAt = null,
        endAt = null,
        timezone = null,
        allDay = true,
        createdAt = now,
        updatedAt = now,
    )

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(EventController(events))
    }

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun dateOnlyEventKeepsItsCivilDate() {
        every { events.create(owner, any(), any()) } returns dateOnly
        mvc.perform(
            post("/api/v1/events")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"Policy renewal","category":"POLICY_RENEWAL","eventDate":"2026-03-01","allDay":true}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.eventDate").value("2026-03-01"))
            .andExpect(jsonPath("$.startAt").value(org.hamcrest.Matchers.nullValue()))
    }

    @Test
    fun mixedDateAndInstantIsRejectedByTheService() {
        every { events.create(owner, any(), any()) } throws
            BadRequestException("VALIDATION_FAILED", "A date-only event must not have an instant")
        mvc.perform(
            post("/api/v1/events")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"title":"Bad","eventDate":"2026-03-01","startAt":"2026-03-01T09:00:00Z","allDay":true}"""
                )
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
    }

    @Test
    fun timedEventReturnsTheInstantAndZone() {
        val timed = dateOnly.copy(
            eventDate = null,
            startAt = Instant.parse("2026-03-01T09:00:00Z"),
            timezone = "Europe/Paris",
            allDay = false,
        )
        every { events.create(owner, any(), any()) } returns timed
        mvc.perform(
            post("/api/v1/events")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"title":"Appointment","startAt":"2026-03-01T09:00:00Z","timezone":"Europe/Paris","allDay":false}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.startAt").value("2026-03-01T09:00:00Z"))
            .andExpect(jsonPath("$.timezone").value("Europe/Paris"))
    }

    @Test
    fun anotherAccountsEventIsNotFound() {
        every { events.get(owner, id) } throws NotFoundException("EVENT_NOT_FOUND", "Event not found")
        mvc.perform(get("/api/v1/events/$id").principal(principal()))
            .andExpect(status().isNotFound)
    }

    @Test
    fun deleteReturnsNoContent() {
        every { events.delete(owner, id, any()) } returns true
        mvc.perform(delete("/api/v1/events/$id").principal(principal()))
            .andExpect(status().isNoContent)
        verify { events.delete(owner, id, any()) }
    }
}
