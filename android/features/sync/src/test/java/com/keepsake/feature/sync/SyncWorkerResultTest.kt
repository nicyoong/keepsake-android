package com.keepsake.feature.sync

import androidx.work.ListenableWorker
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncWorkerResultTest {

    @Test
    fun `offline and failed syncs retry`() {
        assertEquals(ListenableWorker.Result.retry(), syncWorkerResult(SyncEngine.OFFLINE))
        assertEquals(ListenableWorker.Result.retry(), syncWorkerResult(SyncEngine.FAILED))
        assertEquals(ListenableWorker.Result.retry(), syncWorkerResult(SyncEngine.SYNCING))
    }

    @Test
    fun `an auth failure is not retried`() {
        assertEquals(ListenableWorker.Result.failure(), syncWorkerResult(SyncEngine.AUTH_REQUIRED))
    }

    @Test
    fun `a finished sync succeeds`() {
        assertEquals(ListenableWorker.Result.success(), syncWorkerResult(SyncEngine.SYNCED))
        assertEquals(ListenableWorker.Result.success(), syncWorkerResult("OTHER"))
    }
}
