package com.keepsake.domain.automation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ScheduleSpecTest {

    @Test
    fun `schedule specs round trip and triggers default to future`() {
        val spec: ScheduleSpec = ScheduleSpec.RelativeToDueDate("2026-06-15", 30, 9, "UTC")
        assertEquals(spec, Json.decodeFromString<ScheduleSpec>(Json.encodeToString(spec)))
        val trigger = PlannedTrigger(idempotencyKey = "k", atEpochMs = 1_000L, localDate = "2026-01-01")
        assertFalse(trigger.missed)
        assertEquals(null, trigger.offsetDays)
    }
}
