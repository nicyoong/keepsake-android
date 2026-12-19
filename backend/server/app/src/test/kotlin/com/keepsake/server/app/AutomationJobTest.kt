package com.keepsake.server.app

import com.keepsake.server.domain.automation.AutomationRepository
import com.keepsake.server.domain.automation.AutomationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class AutomationJobTest {
    @Test
    fun `job processes pending work and tolerates failure`() {
        val repo = mockk<AutomationRepository>()
        every { repo.pendingEvents(any(), 20) } returns emptyList()
        every { repo.accountsWithDueNotifications(any()) } returns emptyList()
        AutomationJob(AutomationService(repo, clock = { 1_000L })).run()
        verify { repo.pendingEvents(1_000L, 20) }
        verify { repo.accountsWithDueNotifications(1_000L) }
        val broken = mockk<AutomationRepository>()
        every { broken.pendingEvents(any(), 20) } throws IllegalStateException("database offline")
        AutomationJob(AutomationService(broken, clock = { 1_000L })).run()
        verify { broken.pendingEvents(1_000L, 20) }
    }
}
