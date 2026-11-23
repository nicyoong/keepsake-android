package com.keepsake.domain.timeline

import java.time.Duration

/** Result of comparing stored reminders with the work the operating system holds. */
data class ReminderReconcileReport(
    val checked: Int = 0,
    val rescheduled: Int = 0,
    val missed: Int = 0,
    val failed: Int = 0,
)

/**
 * Compares every pending reminder with the device and repairs the difference. A pending
 * reminder without work is scheduled again, a trigger older than the grace period is
 * marked failed instead of firing late, and a rejected schedule is recorded as a failure.
 * Runs after reboot, a time zone change, a clock change and at startup, so stale work
 * cannot remain indefinitely.
 */
class ReconcileReminders(
    private val reminders: ReminderRepository,
    private val scheduler: ReminderScheduler,
    private val clock: TimelineClock,
    private val grace: Duration = Duration.ofHours(DEFAULT_GRACE_HOURS),
) {
    suspend fun reconcile(): ReminderReconcileReport {
        val now = clock.now()
        val at = now.toEpochMilli()
        var rescheduled = 0
        var missed = 0
        var failed = 0
        val pending = reminders.pending(now)
        pending.forEach { reminder ->
            if (reminder.triggerAt.isBefore(now.minus(grace))) {
                scheduler.cancel(reminder.id)
                reminders.markFailed(reminder.id, REASON_MISSED, at)
                missed++
            } else if (!scheduler.isScheduled(reminder.id)) {
                when (scheduler.schedule(reminder)) {
                    ScheduleOutcome.SCHEDULED -> {
                        reminders.markScheduled(listOf(reminder.id), at)
                        rescheduled++
                    }
                    ScheduleOutcome.NOTIFICATIONS_DISABLED ->
                        {
                            reminders.markFailed(reminder.id, SyncEventReminders.REASON_DISABLED, at)
                            failed++
                        }
                    ScheduleOutcome.FAILED ->
                        {
                            reminders.markFailed(reminder.id, SyncEventReminders.REASON_FAILED, at)
                            failed++
                        }
                }
            }
        }
        return ReminderReconcileReport(pending.size, rescheduled, missed, failed)
    }

    companion object {
        const val DEFAULT_GRACE_HOURS = 6L
        const val REASON_MISSED = "missed_trigger"
    }
}
