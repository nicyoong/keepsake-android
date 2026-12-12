package com.keepsake.server.persistence.sync

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EventSyncMapperTest {

    @Test
    fun `a date only event stays a civil date`() {
        val row = EventSyncMapper.newRow(
            UUID.randomUUID(), UUID.randomUUID(), Instant.EPOCH,
            mapOf("title" to "Rent", "category" to "PAYMENT_DUE", "allDay" to "true", "eventDate" to "2026-04-01"),
        )
        assertEquals("2026-04-01", EventSyncMapper.payload(row)["eventDate"])
        assertNull(row.startAt)
    }

    @Test
    fun `a timed event keeps its instant and zone`() {
        val row = EventSyncMapper.newRow(
            UUID.randomUUID(), UUID.randomUUID(), Instant.EPOCH,
            mapOf(
                "title" to "Call", "category" to "APPOINTMENT", "allDay" to "false",
                "startAt" to "2026-04-01T10:00:00Z", "timezone" to "Europe/Paris",
            ),
        )
        assertEquals(Instant.parse("2026-04-01T10:00:00Z"), row.startAt)
        assertEquals("Europe/Paris", row.timezone)
    }
}
