package com.keepsake.core.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Schedules the periodic automation worker with a stable unique name. */
@Singleton
class AutomationWorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun ensurePeriodic(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<AutomationWorker>(15, TimeUnit.MINUTES)
                .addTag(AutomationWorker.UNIQUE_TAG)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    AutomationWorker.UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
                .result
                .get()
            true
        }.getOrDefault(false)
    }
}
