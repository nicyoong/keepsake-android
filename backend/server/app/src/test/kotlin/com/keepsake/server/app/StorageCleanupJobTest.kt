package com.keepsake.server.app

import com.keepsake.server.domain.storage.CleanupReport
import com.keepsake.server.domain.storage.StorageMaintenance
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Test

class StorageCleanupJobTest {
    private val maintenance = mockk<StorageMaintenance>()
    private val job = StorageCleanupJob(maintenance)

    @Test
    fun `a finished cleanup is reported`() {
        every { maintenance.run() } returns CleanupReport(1, 2, 3, 4)
        job.run()
        verify(exactly = 1) { maintenance.run() }
    }

    @Test
    fun `a failed cleanup is logged, not thrown`() {
        every { maintenance.run() } throws IllegalStateException("storage is down")
        assertDoesNotThrow { job.run() }
        verify(exactly = 1) { maintenance.run() }
    }
}
