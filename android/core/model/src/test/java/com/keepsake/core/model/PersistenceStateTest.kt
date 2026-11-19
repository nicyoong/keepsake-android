package com.keepsake.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersistenceStateTest {

    @Test
    fun `stored status codes are stable`() {
        assertEquals(
            listOf("LOCAL", "PENDING", "SYNCED", "CONFLICT", "FAILED"),
            SyncStatus.entries.map { it.name },
        )
        assertEquals(
            listOf("PENDING", "IN_FLIGHT", "FAILED", "COMPLETED"),
            SyncOperationStatus.entries.map { it.name },
        )
        assertEquals(
            listOf("QUEUED", "RUNNING", "SUCCEEDED", "FAILED", "CANCELLED"),
            ProcessingJobStatus.entries.map { it.name },
        )
    }

    @Test
    fun `job statuses expose terminal states`() {
        assertTrue(ProcessingJobStatus.SUCCEEDED.isTerminal)
        assertTrue(ProcessingJobStatus.CANCELLED.isTerminal)
        assertFalse(ProcessingJobStatus.RUNNING.isTerminal)
        assertTrue(SyncOperationStatus.COMPLETED.isTerminal)
        assertFalse(SyncOperationStatus.PENDING.isTerminal)
    }
}
