package com.keepsake.core.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.keepsake.domain.automation.AutomationAccountProvider
import com.keepsake.domain.automation.AutomationEngine
import com.keepsake.domain.automation.AutomationStore
import com.keepsake.domain.automation.NotificationStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Processes durable automation events and delivers due notifications. */
@HiltWorker
class AutomationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val engine: AutomationEngine,
    private val store: AutomationStore,
    private val accountProvider: AutomationAccountProvider,
    private val notifier: AutomationNotifications,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        engine.processPending()
        val now = System.currentTimeMillis()
        val accountId = accountProvider.activeAccountId()
        val due = store.notifications(accountId).filter {
            it.status == NotificationStatus.SCHEDULED && it.scheduledAt <= now
        }
        for (item in due) {
            val dispatched = item.dispatched(now)
            store.saveNotification(dispatched)
            if (notifier.notify(dispatched)) store.saveNotification(dispatched.delivered(now))
        }
    }.fold({ Result.success() }, { Result.retry() })

    companion object {
        const val UNIQUE_NAME = "keepsake.automation.periodic"
        const val UNIQUE_TAG = "keepsake.automation"
    }
}
