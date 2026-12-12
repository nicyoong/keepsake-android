package com.keepsake.feature.sync

import androidx.work.ListenableWorker
import org.junit.Assert.assertEquals
import org.junit.Test

internal class SyncWorkerTest {

    @Test
    fun `offline and transient failures retry`() {
        assertEquals(ListenableWorker.Result.retry(), syncWorkerResult(SyncEngine.OFFLINE))
        assertEquals(ListenableWorker.Result.retry(), syncWorkerResult(SyncEngine.FAILED))
    }

    @Test
    fun `an authentication failure does not spin`() {
        assertEquals(ListenableWorker.Result.failure(), syncWorkerResult(SyncEngine.AUTH_REQUIRED))
    }

    @Test
    fun `a reconciled run succeeds`() {
        assertEquals(ListenableWorker.Result.success(), syncWorkerResult(SyncEngine.UP_TO_DATE))
        assertEquals(ListenableWorker.Result.success(), syncWorkerResult(SyncEngine.CONFLICTS))
    }
}
