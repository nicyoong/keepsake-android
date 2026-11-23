package com.keepsake.core.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.keepsake.domain.timeline.ReconcileReminders
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Repairs the difference between stored reminders and device work after a reboot, a time
 * change, a time zone change or an app update. It is idempotent, so repeated runs are
 * harmless.
 */
@HiltWorker
class ReminderMaintenanceWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val reconcile: ReconcileReminders,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        reconcile.reconcile()
        Result.success()
    }.getOrElse { Result.retry() }
}

/** Schedules maintenance when the device or the app changed underneath the reminders. */
class ReminderMaintenanceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> enqueue(context)
        }
    }

    companion object {
        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<ReminderMaintenanceWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ReminderWork.MAINTENANCE_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
