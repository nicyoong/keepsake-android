package com.keepsake.core.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderScheduler
import com.keepsake.domain.timeline.ScheduleOutcome
import com.keepsake.domain.timeline.TimelineClock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One unique persisted work item per reminder. WorkManager survives reboot, but it is not
 * an exact alarm: a reminder may be delivered later than the trigger instant. When the
 * user has notifications turned off nothing is enqueued and the outcome says so rather
 * than pretending the reminder is scheduled.
 */
@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifier: ReminderNotifier,
    private val clock: TimelineClock,
) : ReminderScheduler {

    override suspend fun schedule(reminder: Reminder): ScheduleOutcome {
        if (!notifier.canPost()) return ScheduleOutcome.NOTIFICATIONS_DISABLED
        return withContext(Dispatchers.IO) {
            runCatching {
                val delay = reminder.triggerAt.toEpochMilli() - clock.now().toEpochMilli()
                val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInputData(workDataOf(ReminderWork.KEY_REMINDER_ID to reminder.id))
                    .setInitialDelay(delay.coerceAtLeast(0), TimeUnit.MILLISECONDS)
                    .addTag(ReminderWork.REMINDER_TAG)
                    .addTag(ReminderWork.eventTag(reminder.eventId))
                    .build()
                WorkManager.getInstance(context)
                    .enqueueUniqueWork(
                        ReminderWork.uniqueName(reminder.id),
                        ExistingWorkPolicy.REPLACE,
                        request,
                    )
                    .result
                    .get()
                ScheduleOutcome.SCHEDULED
            }.getOrDefault(ScheduleOutcome.FAILED)
        }
    }

    override suspend fun cancel(reminderId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(ReminderWork.uniqueName(reminderId))
    }

    override suspend fun cancelEvent(eventId: String) {
        WorkManager.getInstance(context).cancelAllWorkByTag(ReminderWork.eventTag(eventId))
    }

    override suspend fun isScheduled(reminderId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(ReminderWork.uniqueName(reminderId))
                .get()
                .any { !it.state.isFinished && it.state != WorkInfo.State.CANCELLED }
        }.getOrDefault(false)
    }

    override suspend fun notificationsAllowed(): Boolean = notifier.canPost()
}
