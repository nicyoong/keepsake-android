package com.keepsake.core.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderScheduler
import com.keepsake.domain.timeline.TimelineClock
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration

/**
 * Delivers one reminder when its persisted work fires. Only the reminder id travels
 * through WorkManager. If the device clock moved back, the reminder is scheduled again
 * for the remaining time instead of firing early.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val reminders: ReminderRepository,
    private val deliverReminder: DeliverReminder,
    private val scheduler: ReminderScheduler,
    private val clock: TimelineClock,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(ReminderWork.KEY_REMINDER_ID) ?: return Result.failure()
        val reminder = reminders.byId(id) ?: return Result.success()
        if (reminder.triggerAt.isAfter(clock.now().plus(EARLY_TOLERANCE))) {
            scheduler.schedule(reminder)
            return Result.success()
        }
        deliverReminder.deliver(id)
        return Result.success()
    }

    companion object {
        private val EARLY_TOLERANCE: Duration = Duration.ofMinutes(1)
    }
}
