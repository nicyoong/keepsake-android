package com.keepsake.feature.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncSchedulerTest {
    private lateinit var context: Context
    private lateinit var scheduler: SyncScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        scheduler = SyncScheduler(context)
    }

    @Test
    fun `repeated manual requests keep one unique worker`() {
        scheduler.requestSync()
        scheduler.requestSync()

        val work = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(SyncScheduler.UNIQUE_SYNC).get()

        assertEquals(1, work.size)
        assertEquals(NetworkType.CONNECTED, work.single().constraints.requiredNetworkType)
    }

    @Test
    fun `periodic work is registered once`() {
        scheduler.ensurePeriodic()
        scheduler.ensurePeriodic()

        val work = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(SyncScheduler.PERIODIC_SYNC).get()

        assertEquals(1, work.size)
    }
}
