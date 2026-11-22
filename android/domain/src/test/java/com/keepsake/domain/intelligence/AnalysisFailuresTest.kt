package com.keepsake.domain.intelligence

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AnalysisFailuresTest {

    private val repository = mockk<IntelligenceRepository>(relaxed = true)

    @Test
    fun `a missing text result records NO_TEXT`() = runTest {
        coEvery { repository.recordFailure(any(), any(), any(), any(), any()) } returns true
        AnalysisFailures(repository, { 4L }).noText("d1", 2)
        coVerify { repository.recordFailure("d1", 2, "intelligence-1", "NO_TEXT", 4L) }
    }

    @Test
    fun `an exception records its type name only`() = runTest {
        coEvery { repository.recordFailure(any(), any(), any(), any(), any()) } returns true
        AnalysisFailures(repository, { 4L }).exception("d1", 2, IllegalStateException("secret"))
        coVerify {
            repository.recordFailure("d1", 2, "intelligence-1", "IllegalStateException", 4L)
        }
    }
}
