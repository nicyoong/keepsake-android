package com.keepsake.core.reminders

import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineRepository

/** What happened when one reminder came due. */
enum class DeliveryOutcome { DELIVERED, SKIPPED, CANCELLED, FAILED }

/** Posts a reminder notification. Separated so delivery logic is testable without Android. */
interface ReminderNotifier {
    fun canPost(): Boolean

    fun notify(reminder: Reminder, event: TimelineEvent): Boolean
}

/**
 * Delivers one due reminder. A completed, dismissed or deleted event drops its reminder
 * instead of notifying, a denied permission is recorded as a failed delivery rather than
 * a silent success, and the state is written only after the notification manager accepted
 * the notification.
 */
class DeliverReminder(
    private val reminders: ReminderRepository,
    private val events: TimelineRepository,
    private val notifier: ReminderNotifier,
    private val clock: TimelineClock,
) {
    suspend fun deliver(reminderId: String): DeliveryOutcome {
        val at = clock.now().toEpochMilli()
        val reminder = reminders.byId(reminderId) ?: return DeliveryOutcome.SKIPPED
        if (!reminder.isPending) return DeliveryOutcome.SKIPPED
        val event = events.event(reminder.eventId)
        if (event == null || event.isCompleted || event.isDismissed) {
            reminders.cancel(reminderId, at)
            return DeliveryOutcome.CANCELLED
        }
        if (!notifier.canPost()) {
            reminders.markFailed(reminderId, REASON_DISABLED, at)
            return DeliveryOutcome.FAILED
        }
        return if (notifier.notify(reminder, event)) {
            reminders.markDelivered(reminderId, at)
            DeliveryOutcome.DELIVERED
        } else {
            reminders.markFailed(reminderId, REASON_POST_FAILED, at)
            DeliveryOutcome.FAILED
        }
    }

    companion object {
        const val REASON_DISABLED = "notifications_disabled"
        const val REASON_POST_FAILED = "post_failed"
    }
}
