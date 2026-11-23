package com.keepsake.core.reminders

import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.FixedTimelineClock
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderPlan
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderState
import com.keepsake.domain.timeline.ReminderType
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineDocument
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineOverview
import com.keepsake.domain.timeline.TimelineQuery
import com.keepsake.domain.timeline.TimelineRepository
import com.keepsake.domain.timeline.TimelineSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliverReminderTest {
    private val now = Instant.parse("2026-06-01T08:00:00Z")
    private val clock: TimelineClock = FixedTimelineClock(now, ZoneId.of("Europe/Berlin"))

    private val event = TimelineEvent(
        id = "e1",
        title = "Insurance renewal",
        description = null,
        category = EventCategory.POLICY_RENEWAL,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 6, 1)),
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun reminder(state: ReminderState = ReminderState.SCHEDULED, enabled: Boolean = true) = Reminder(
        id = "r1",
        eventId = "e1",
        triggerAt = now,
        type = ReminderType.AT_TIME,
        enabled = enabled,
        state = state,
        notificationId = 7,
        createdAt = 1L,
    )

    @Test
    fun `a due reminder is delivered and marked delivered`() = runTest {
        val reminders = FakeReminders(reminder())
        val notifier = FakeNotifier()

        val outcome = deliver(reminders, notifier).deliver("r1")

        assertEquals(DeliveryOutcome.DELIVERED, outcome)
        assertEquals(ReminderState.DELIVERED, reminders.stored.single().state)
        assertEquals(1, notifier.posted.size)
    }

    @Test
    fun `a denied permission is recorded as a failed delivery`() = runTest {
        val reminders = FakeReminders(reminder())
        val notifier = FakeNotifier(allowed = false)

        val outcome = deliver(reminders, notifier).deliver("r1")

        assertEquals(DeliveryOutcome.FAILED, outcome)
        assertEquals(ReminderState.FAILED, reminders.stored.single().state)
        assertEquals(DeliverReminder.REASON_DISABLED, reminders.stored.single().failureReason)
        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `a dismissed event cancels instead of notifying`() = runTest {
        val reminders = FakeReminders(reminder())
        val notifier = FakeNotifier()
        val dismissed = event.copy(dismissedAt = 5L)

        val outcome = deliver(reminders, notifier, dismissed).deliver("r1")

        assertEquals(DeliveryOutcome.CANCELLED, outcome)
        assertEquals(ReminderState.CANCELLED, reminders.stored.single().state)
    }

    @Test
    fun `a disabled or already delivered reminder is skipped`() = runTest {
        val disabled = FakeReminders(reminder(enabled = false))
        val delivered = FakeReminders(reminder(state = ReminderState.DELIVERED))

        assertEquals(DeliveryOutcome.SKIPPED, deliver(disabled, FakeNotifier()).deliver("r1"))
        assertEquals(DeliveryOutcome.SKIPPED, deliver(delivered, FakeNotifier()).deliver("r1"))
    }

    @Test
    fun `a notification that fails to post is a failure`() = runTest {
        val reminders = FakeReminders(reminder())

        val outcome = deliver(reminders, FakeNotifier(accepts = false)).deliver("r1")

        assertEquals(DeliveryOutcome.FAILED, outcome)
        assertEquals(DeliverReminder.REASON_POST_FAILED, reminders.stored.single().failureReason)
    }

    private fun deliver(
        reminders: FakeReminders,
        notifier: FakeNotifier,
        stored: TimelineEvent = event,
    ) = DeliverReminder(reminders, FakeEvents(stored), notifier, clock)

    private class FakeNotifier(
        private val allowed: Boolean = true,
        private val accepts: Boolean = true,
    ) : ReminderNotifier {
        val posted = mutableListOf<Reminder>()
        override fun canPost(): Boolean = allowed
        override fun notify(reminder: Reminder, event: TimelineEvent): Boolean {
            if (accepts) posted += reminder
            return accepts
        }
    }

    private class FakeEvents(private val event: TimelineEvent?) : TimelineRepository {
        override fun observe(query: TimelineQuery): Flow<TimelineSnapshot> =
            flowOf(TimelineSnapshot(com.keepsake.domain.timeline.DateWindow(null, null), emptyList(), emptyList(), false))
        override fun observeOverview(soonDays: Int): Flow<TimelineOverview> = flowOf(TimelineOverview())
        override fun observeDensity(month: YearMonth): Flow<Map<LocalDate, Int>> = flowOf(emptyMap())
        override fun observeEvent(id: String): Flow<TimelineEvent?> = flowOf(event)
        override suspend fun event(id: String): TimelineEvent? = event
        override suspend fun documents(): List<TimelineDocument> = emptyList()
    }

    private class FakeReminders(vararg initial: Reminder) : ReminderRepository {
        val stored = initial.toMutableList()
        override fun observeForEvent(eventId: String): Flow<List<Reminder>> = flowOf(stored)
        override suspend fun byId(id: String): Reminder? = stored.firstOrNull { it.id == id }
        override suspend fun pending(now: Instant, limit: Int): List<Reminder> = stored
        override suspend fun replaceForEvent(eventId: String, plans: List<ReminderPlan>, at: Long) = stored
        override suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Boolean = true
        override suspend fun markScheduled(ids: List<String>, at: Long): Int = ids.size
        override suspend fun markDelivered(id: String, at: Long): Boolean {
            update(id) { it.copy(state = ReminderState.DELIVERED) }
            return true
        }
        override suspend fun markFailed(id: String, reason: String, at: Long): Boolean {
            update(id) { it.copy(state = ReminderState.FAILED, failureReason = reason) }
            return true
        }
        override suspend fun cancel(id: String, at: Long): Boolean {
            update(id) { it.copy(state = ReminderState.CANCELLED, enabled = false) }
            return true
        }
        override suspend fun cancelForEvent(eventId: String, at: Long): Int = 1
        private fun update(id: String, change: (Reminder) -> Reminder) {
            val index = stored.indexOfFirst { it.id == id }
            if (index >= 0) stored[index] = change(stored[index])
        }
    }
}
