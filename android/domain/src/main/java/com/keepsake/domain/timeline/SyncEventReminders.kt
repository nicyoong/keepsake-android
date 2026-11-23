package com.keepsake.domain.timeline

/** What one reminder synchronisation changed. */
data class ReminderSyncResult(
    val scheduled: Int = 0,
    val failed: Int = 0,
    val removed: Boolean = false,
)

/**
 * Brings the stored and scheduled reminders of one event in line with the event and the
 * policy. Obsolete device work is cancelled first, so changing a date cannot leave the
 * old trigger behind. A reminder is only reported as scheduled when the scheduler
 * accepted it.
 */
class SyncEventReminders(
    private val events: TimelineRepository,
    private val reminders: ReminderRepository,
    private val policies: ReminderPolicyRepository,
    private val scheduler: ReminderScheduler,
    private val clock: TimelineClock,
) {
    suspend fun sync(eventId: String): ReminderSyncResult {
        val at = clock.now().toEpochMilli()
        val event = events.event(eventId)
        if (event == null) {
            scheduler.cancelEvent(eventId)
            reminders.cancelForEvent(eventId, at)
            return ReminderSyncResult(removed = true)
        }
        val plans = ReminderPlanner.plan(event, policies.current(), clock.zone(), clock.now())
        val stored = reminders.replaceForEvent(eventId, plans, at)
        scheduler.cancelEvent(eventId)
        var scheduled = 0
        var failed = 0
        val accepted = mutableListOf<String>()
        stored.filter { it.isPending }.forEach { reminder ->
            when (scheduler.schedule(reminder)) {
                ScheduleOutcome.SCHEDULED -> {
                    accepted += reminder.id
                    scheduled++
                }
                // Nothing is scheduled, but the reminder stays wanted so granting the
                // permission later lets reconciliation schedule it.
                ScheduleOutcome.NOTIFICATIONS_DISABLED -> failed++
                ScheduleOutcome.FAILED -> {
                    reminders.markFailed(reminder.id, REASON_FAILED, at)
                    failed++
                }
            }
        }
        if (accepted.isNotEmpty()) reminders.markScheduled(accepted, at)
        return ReminderSyncResult(scheduled = scheduled, failed = failed)
    }

    companion object {
        const val REASON_DISABLED = "notifications_disabled"
        const val REASON_FAILED = "enqueue_failed"
    }
}
