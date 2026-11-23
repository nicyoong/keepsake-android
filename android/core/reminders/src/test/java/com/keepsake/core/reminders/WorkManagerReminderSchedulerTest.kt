package com.keepsake.core.reminders

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderType
import com.keepsake.domain.timeline.ScheduleOutcome
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.FixedTimelineClock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkManagerReminderSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val clock: TimelineClock = FixedTimelineClock(
        Instant.parse("2026-06-01T08:00:00Z"),
        ZoneId.of("Europe/Berlin"),
    )

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
    }

    @Test
    fun `a reminder becomes one unique piece of work that can be cancelled`() = runTest {
        val scheduler = WorkManagerReminderScheduler(context, FakeNotifier(), clock)

        assertEquals(ScheduleOutcome.SCHEDULED, scheduler.schedule(reminder()))
        assertTrue(scheduler.isScheduled("r1"))

        scheduler.cancelEvent("e1")

        assertFalse(scheduler.isScheduled("r1"))
    }

    @Test
    fun `rescheduling the same reminder replaces its work`() = runTest {
        val scheduler = WorkManagerReminderScheduler(context, FakeNotifier(), clock)

        scheduler.schedule(reminder())
        scheduler.schedule(reminder())

        assertTrue(scheduler.isScheduled("r1"))
    }

    @Test
    fun `nothing is scheduled when notifications are not allowed`() = runTest {
        val scheduler = WorkManagerReminderScheduler(context, FakeNotifier(allowed = false), clock)

        assertEquals(ScheduleOutcome.NOTIFICATIONS_DISABLED, scheduler.schedule(reminder()))
        assertFalse(scheduler.isScheduled("r1"))
    }

    private fun reminder() = Reminder(
        id = "r1",
        eventId = "e1",
        triggerAt = clock.now().plusSeconds(3_600),
        type = ReminderType.AT_TIME,
        notificationId = 1,
        createdAt = 1L,
    )

    private class FakeNotifier(private val allowed: Boolean = true) : ReminderNotifier {
        override fun canPost(): Boolean = allowed
        override fun notify(reminder: Reminder, event: TimelineEvent): Boolean = allowed
    }
}
