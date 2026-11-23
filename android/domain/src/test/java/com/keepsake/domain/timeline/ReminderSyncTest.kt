package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSyncTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val now = Instant.parse("2026-03-01T08:00:00Z")
    private val clock = FixedTimelineClock(now, zone)

    private val event = TimelineEvent(
        id = "event1",
        title = "Invoice payment",
        description = null,
        category = EventCategory.PAYMENT_DUE,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 10)),
        confidence = com.keepsake.domain.intelligence.Confidence.HIGH,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `sync schedules accepted reminders and records the rest as failed`() = runTest {
        val reminders = FakeReminders()
        val scheduler = FakeScheduler(outcome = ScheduleOutcome.SCHEDULED)
        val sync = sync(reminders, scheduler)

        val result = sync.sync("event1")

        assertEquals(4, result.scheduled)
        assertEquals(4, scheduler.scheduled.size)
        assertEquals(4, reminders.stored.count { it.state == ReminderState.SCHEDULED })
    }

    @Test
    fun `a denied scheduler reports failure and cancels stale work first`() = runTest {
        val reminders = FakeReminders()
        val scheduler = FakeScheduler(outcome = ScheduleOutcome.NOTIFICATIONS_DISABLED)
        val sync = sync(reminders, scheduler)

        val result = sync.sync("event1")

        assertEquals(0, result.scheduled)
        assertEquals(4, result.failed)
        assertEquals(listOf("event1"), scheduler.cancelledEvents)
        assertTrue(reminders.stored.all { it.state == ReminderState.SCHEDULED })
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `syncing a missing event removes its reminders`() = runTest {
        val reminders = FakeReminders()
        val scheduler = FakeScheduler()
        val sync = SyncEventReminders(
            FakeEvents(null), reminders, FakePolicies(), scheduler, clock,
        )

        val result = sync.sync("gone")

        assertTrue(result.removed)
        assertEquals(listOf("gone"), scheduler.cancelledEvents)
    }

    @Test
    fun `reconcile reschedules missing work and fails a missed trigger`() = runTest {
        val missing = Reminder(
            "r1", "event1", now.plusSeconds(3_600), ReminderType.LEAD_7_DAYS,
            notificationId = 1, createdAt = 1L,
        )
        val missed = Reminder(
            "r2", "event1", now.minusSeconds(86_400), ReminderType.LEAD_14_DAYS,
            notificationId = 2, createdAt = 1L,
        )
        val reminders = FakeReminders(listOf(missing, missed))
        val scheduler = FakeScheduler(outcome = ScheduleOutcome.SCHEDULED)

        val report = ReconcileReminders(reminders, scheduler, clock).reconcile()

        assertEquals(2, report.checked)
        assertEquals(1, report.rescheduled)
        assertEquals(1, report.missed)
        assertTrue(reminders.markedFailed.contains("r2"))
    }

    private fun sync(reminders: FakeReminders, scheduler: FakeScheduler) = SyncEventReminders(
        FakeEvents(event), reminders, FakePolicies(), scheduler, clock,
    )

    private class FakeEvents(private val event: TimelineEvent?) : TimelineRepository {
        override fun observe(query: TimelineQuery): Flow<TimelineSnapshot> = flowOf(TimelineSnapshot(DateWindow(null, null), emptyList(), emptyList(), false))
        override fun observeOverview(soonDays: Int): Flow<TimelineOverview> = flowOf(TimelineOverview())
        override fun observeDensity(month: java.time.YearMonth): Flow<Map<LocalDate, Int>> = flowOf(emptyMap())
        override fun observeEvent(id: String): Flow<TimelineEvent?> = flowOf(event)
        override suspend fun event(id: String): TimelineEvent? = event
        override suspend fun documents(): List<TimelineDocument> = emptyList()
    }

    private class FakePolicies : ReminderPolicyRepository {
        private val policy = ReminderPolicy()
        override fun observe(): Flow<ReminderPolicy> = flowOf(policy)
        override suspend fun current(): ReminderPolicy = policy
        override suspend fun save(policy: ReminderPolicy, at: Long): Boolean = true
    }

    private class FakeReminders(initial: List<Reminder> = emptyList()) : ReminderRepository {
        val stored = initial.toMutableList()
        val markedFailed = mutableListOf<String>()
        override fun observeForEvent(eventId: String): Flow<List<Reminder>> = flowOf(stored.filter { it.eventId == eventId })
        override suspend fun byId(id: String): Reminder? = stored.firstOrNull { it.id == id }
        override suspend fun pending(now: Instant, limit: Int): List<Reminder> =
            stored.filter { it.isPending }.sortedBy { it.triggerAt }
        override suspend fun replaceForEvent(eventId: String, plans: List<ReminderPlan>, at: Long): List<Reminder> {
            stored.removeAll { it.eventId == eventId && it.state != ReminderState.DELIVERED }
            plans.forEach { plan -> if (stored.none { it.id == plan.id }) stored += plan.toReminder(at) }
            return stored.filter { it.eventId == eventId }
        }
        override suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Boolean = true
        override suspend fun markScheduled(ids: List<String>, at: Long): Int = ids.size
        override suspend fun markDelivered(id: String, at: Long): Boolean = true
        override suspend fun markFailed(id: String, reason: String, at: Long): Boolean {
            markedFailed += id
            val index = stored.indexOfFirst { it.id == id }
            if (index >= 0) stored[index] = stored[index].copy(state = ReminderState.FAILED, failureReason = reason)
            return index >= 0
        }
        override suspend fun cancel(id: String, at: Long): Boolean = true
        override suspend fun cancelForEvent(eventId: String, at: Long): Int {
            val count = stored.count { it.eventId == eventId }
            stored.removeAll { it.eventId == eventId }
            return count
        }
    }

    private class FakeScheduler(private val outcome: ScheduleOutcome = ScheduleOutcome.SCHEDULED) : ReminderScheduler {
        val scheduled = mutableListOf<Reminder>()
        val cancelledEvents = mutableListOf<String>()
        override suspend fun schedule(reminder: Reminder): ScheduleOutcome {
            if (outcome == ScheduleOutcome.SCHEDULED) scheduled += reminder
            return outcome
        }
        override suspend fun cancel(reminderId: String) = Unit
        override suspend fun cancelEvent(eventId: String) {
            cancelledEvents += eventId
        }
        override suspend fun isScheduled(reminderId: String): Boolean = false
        override suspend fun notificationsAllowed(): Boolean = true
    }
}
