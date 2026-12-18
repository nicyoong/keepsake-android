package com.keepsake.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.keepsake.core.reminders.AutomationWorkScheduler
import com.keepsake.domain.ingest.ReconcileIngestion
import com.keepsake.domain.processing.ReconcileProcessing
import com.keepsake.domain.timeline.ReconcileReminders
import com.keepsake.feature.sync.SyncScheduler
import com.keepsake.feature.sync.TransferScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class KeepsakeApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var reconcileIngestion: ReconcileIngestion

    @Inject
    lateinit var reconcileProcessing: ReconcileProcessing

    @Inject
    lateinit var reconcileReminders: ReconcileReminders

    @Inject
    lateinit var syncScheduler: SyncScheduler

    @Inject
    lateinit var transferScheduler: TransferScheduler

    @Inject
    lateinit var automationScheduler: AutomationWorkScheduler

    private val recoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Recovery is best effort: a storage problem at startup must not take the app down.
        recoveryScope.launch { runCatching { reconcileIngestion() } }
        recoveryScope.launch { runCatching { reconcileProcessing() } }
        recoveryScope.launch { runCatching { reconcileReminders.reconcile() } }
        recoveryScope.launch { runCatching { syncScheduler.ensurePeriodic() } }
        recoveryScope.launch { runCatching { automationScheduler.ensurePeriodic() } }
        recoveryScope.launch { runCatching { transferScheduler.ensurePeriodic() } }
    }
}
