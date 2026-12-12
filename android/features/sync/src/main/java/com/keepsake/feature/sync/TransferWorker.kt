package com.keepsake.feature.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** One transfer attempt. Both stores persist progress, so a retry resumes. */
@HiltWorker
class TransferWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val engine: DocumentTransferEngine,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val result = engine.run()
        return if (result.retryable) Result.retry() else Result.success()
    }
}

@Singleton
class TransferScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun requestTransfers() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_TRANSFER,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<TransferWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build(),
        )
    }

    fun ensurePeriodic() {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_TRANSFER,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<TransferWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    companion object {
        const val UNIQUE_TRANSFER = "keepsake.transfer"
        const val PERIODIC_TRANSFER = "keepsake.transfer.periodic"
    }
}
