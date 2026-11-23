package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.Confidence
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlannerTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val now = Instant.parse("2026-03-01T08:00:00Z")
    private val policy = ReminderPolicy()

    private fun event(
        category: EventCategory = EventCategory.PAYMENT_DUE,
        timing: EventTiming = EventTiming.DateOnly(LocalDate.of(2026, 4, 10)),
        leads: Set<Int>? = null,
        confidence: Confidence = Confidence.HIGH,
        completedAt: Long? = null,
    ) = TimelineEvent(
        id = "event1",
        title = "Invoice payment",
        description = null,
        category = category,
        timing = timing,
        confidence = confidence,
        completedAt = completedAt,
        reminderLeadDays = leads,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `a date only event fires at the policy hour before its day`() {
        val plans = ReminderPlanner.plan(event(leads = setOf(7)), policy, zone, now)

        assertEquals(1, plans.size)
        assertEquals(ReminderType.LEAD_7_DAYS, plans.single().type)
        assertEquals(
            ZonedDateTime.of(2026, 4, 3, 9, 0, 0, 0, zone).toInstant(),
            plans.single().triggerAt,
        )
    }

    @Test
    fun `a timed event keeps its own time of day`() {
        val start = ZonedDateTime.of(2026, 4, 10, 14, 30, 0, 0, zone).toInstant()
        val plans = ReminderPlanner.plan(
            event(category = EventCategory.APPOINTMENT, timing = EventTiming.Timed(start)),
            policy,
            zone,
            now,
        )

        assertEquals(setOf(1, 0), plans.map { it.leadDays }.toSet())
        assertEquals(start, plans.first { it.leadDays == 0 }.triggerAt)
    }

    @Test
    fun `past triggers are not planned`() {
        val plans = ReminderPlanner.plan(
            event(leads = setOf(30, 14, 7, 1)),
            policy,
            zone,
            Instant.parse("2026-03-25T08:00:00Z"),
        )

        assertEquals(setOf(14, 7, 1), plans.map { it.leadDays }.toSet())
    }

    @Test
    fun `each lead produces a unique stable id`() {
        val plans = ReminderPlanner.plan(event(leads = setOf(30, 7)), policy, zone, now)

        assertEquals(listOf("event1:reminder:30", "event1:reminder:7"), plans.map { it.id })
        assertTrue(plans.map { it.triggerAt }.zipWithNext().all { (a, b) -> a.isBefore(b) })
    }

    @Test
    fun `a completed or non deadline event receives no reminders`() {
        assertTrue(ReminderPlanner.plan(event(completedAt = 5L), policy, zone, now).isEmpty())
        assertTrue(
            ReminderPlanner.plan(event(category = EventCategory.DOCUMENT_ISSUED), policy, zone, now).isEmpty(),
        )
    }

    @Test
    fun `a low confidence event is quiet unless the user opts in`() {
        val uncertain = event(confidence = Confidence.LOW)

        assertTrue(ReminderPlanner.plan(uncertain, policy, zone, now).isEmpty())
        assertEquals(2, ReminderPlanner.plan(uncertain.copy(reminderLeadDays = setOf(7, 1)), policy, zone, now).size)
    }
}
