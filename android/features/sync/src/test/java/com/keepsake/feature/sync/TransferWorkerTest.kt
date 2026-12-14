package com.keepsake.feature.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransferWorkerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val engine = mockk<DocumentTransferEngine>()
    private val factory = object : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters,
        ) = TransferWorker(appContext, workerParameters, engine)
    }

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context, Configuration.Builder().setWorkerFactory(factory).build(),
        )
    }

    @Test
    fun `a retryable run asks WorkManager to retry`() = runTest {
        coEvery { engine.run() } returns TransferRunResult(1, 0, 0, retryable = true)
        assertEquals(ListenableWorker.Result.retry(), worker().doWork())
    }

    @Test
    fun `a finished run succeeds even with failures`() = runTest {
        coEvery { engine.run() } returns TransferRunResult(1, 0, 1, retryable = false)
        assertEquals(ListenableWorker.Result.success(), worker().doWork())
    }

    @Test
    fun `the scheduler enqueues one transfer and one periodic run`() {
        val scheduler = TransferScheduler(context)
        scheduler.requestTransfers()
        scheduler.ensurePeriodic()
        val manager = WorkManager.getInstance(context)
        assertTrue(
            manager.getWorkInfosForUniqueWork(TransferScheduler.UNIQUE_TRANSFER).get().isNotEmpty(),
        )
        assertTrue(
            manager.getWorkInfosForUniqueWork(TransferScheduler.PERIODIC_TRANSFER).get().isNotEmpty(),
        )
    }

    private fun worker() = TestListenableWorkerBuilder<TransferWorker>(context)
        .setWorkerFactory(factory)
        .build()
}
