package com.keepsake.core.database

import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.ReminderPlan
import com.keepsake.domain.timeline.ReminderState
import com.keepsake.domain.timeline.ReminderType
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class ReminderRepositoryTest {
    private val db by lazy { searchDatabase() }
    private val repository by lazy { RoomReminderRepository(db.reminderDao()) }
    private val policies by lazy { RoomReminderPolicyRepository(db.reminderDao()) }

    @After
    fun tearDown() = db.close()

    private suspend fun seedEvent(id: String = "e1") {
        db.timelineEventDao().upsert(timelineEvent(id, LocalDate.of(2026, 6, 1)))
    }

    private fun plan(id: String, at: Instant, leadDays: Int = 7) = ReminderPlan(
        id = id,
        eventId = "e1",
        triggerAt = at,
        type = ReminderType.LEAD_7_DAYS,
        leadDays = leadDays,
    )

    @Test
    fun `replacing reminders cancels obsolete rows and inserts new ones`() = runTest {
        seedEvent()
        repository.replaceForEvent("e1", listOf(plan("r1", Instant.parse("2026-05-01T07:00:00Z"))), 1_000L)

        val stored = repository.replaceForEvent(
            "e1",
            listOf(plan("r2", Instant.parse("2026-05-25T07:00:00Z"))),
            2_000L,
        )

        assertEquals(listOf("r1", "r2"), stored.map { it.id })
        assertEquals(ReminderState.CANCELLED, stored.first { it.id == "r1" }.state)
        assertEquals(ReminderState.SCHEDULED, stored.first { it.id == "r2" }.state)
    }

    @Test
    fun `a delivered reminder is kept and not duplicated`() = runTest {
        seedEvent()
        repository.replaceForEvent("e1", listOf(plan("r1", Instant.parse("2026-05-01T07:00:00Z"))), 1_000L)
        repository.markDelivered("r1", 2_000L)

        val stored = repository.replaceForEvent(
            "e1",
            listOf(plan("r1", Instant.parse("2026-05-01T07:00:00Z"))),
            3_000L,
        )

        assertEquals(1, stored.size)
        assertEquals(ReminderState.DELIVERED, stored.single().state)
    }

    @Test
    fun `a failed reminder is revived when its lead becomes valid again`() = runTest {
        seedEvent()
        repository.replaceForEvent("e1", listOf(plan("r1", Instant.parse("2026-05-01T07:00:00Z"))), 1_000L)
        repository.markFailed("r1", "notifications_disabled", 2_000L)

        val stored = repository.replaceForEvent(
            "e1",
            listOf(plan("r1", Instant.parse("2026-05-02T07:00:00Z"))),
            3_000L,
        )

        assertEquals(ReminderState.SCHEDULED, stored.single().state)
        assertEquals(null, stored.single().failureReason)
    }

    @Test
    fun `pending returns only enabled scheduled reminders soonest first`() = runTest {
        seedEvent()
        repository.replaceForEvent(
            "e1",
            listOf(
                plan("late", Instant.parse("2026-05-20T07:00:00Z")),
                plan("early", Instant.parse("2026-05-01T07:00:00Z")),
            ),
            1_000L,
        )
        repository.setEnabled("late", false, 2_000L)

        val pending = repository.pending(Instant.parse("2026-04-01T00:00:00Z"))

        assertEquals(listOf("early"), pending.map { it.id })
    }

    @Test
    fun `cancelling an event cancels its reminders`() = runTest {
        seedEvent()
        repository.replaceForEvent("e1", listOf(plan("r1", Instant.parse("2026-05-01T07:00:00Z"))), 1_000L)

        repository.cancelForEvent("e1", 2_000L)

        assertEquals(ReminderState.CANCELLED, repository.byId("r1")!!.state)
    }

    @Test
    fun `a policy starts from defaults and persists changes`() = runTest {
        val defaults = policies.current()

        assertEquals(setOf(30, 14, 7, 1), defaults.leadsFor(eventWithCategory(EventCategory.PAYMENT_DUE)))

        policies.save(defaults.withLeads(EventCategory.PAYMENT_DUE, setOf(10, 2)), 1_000L)

        val saved = policies.observe().first()
        assertEquals(setOf(10, 2), saved.leads[EventCategory.PAYMENT_DUE])
        assertTrue(EventCategory.PAYMENT_DUE in saved.enabledCategories)
    }

    private fun eventWithCategory(category: EventCategory) = timelineEvent("x", LocalDate.of(2026, 6, 1))
        .copy(category = category.name)
        .toTimeline()
}
