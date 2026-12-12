package com.keepsake.feature.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** One background attempt. The engine persists every outcome before this returns. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val engine: SyncEngine,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val outcome = engine.sync()
        return syncWorkerResult(outcome.state).also { result ->
            if (result == Result.retry()) {
                setProgress(workDataOf(KEY_STATE to outcome.state))
            }
        }
    }

    companion object {
        const val KEY_STATE = "sync_state"
    }
}

internal fun syncWorkerResult(state: String): androidx.work.ListenableWorker.Result = when (state) {
    SyncEngine.OFFLINE, SyncEngine.FAILED, SyncEngine.SYNCING ->
        androidx.work.ListenableWorker.Result.retry()
    SyncEngine.AUTH_REQUIRED -> androidx.work.ListenableWorker.Result.failure()
    else -> androidx.work.ListenableWorker.Result.success()
}
