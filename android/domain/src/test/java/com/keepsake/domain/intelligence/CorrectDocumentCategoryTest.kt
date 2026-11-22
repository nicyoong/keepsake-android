package com.keepsake.domain.intelligence

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectDocumentCategoryTest {

    @Test
    fun `a user category is passed to the repository with a timestamp`() = runTest {
        val repository = mockk<IntelligenceReviewRepository>()
        coEvery { repository.correctCategory("d1", DocumentCategory.RECEIPT, 7L) } returns true

        assertTrue(CorrectDocumentCategory(repository, now = { 7L }).invoke("d1", DocumentCategory.RECEIPT))
        coVerify { repository.correctCategory("d1", DocumentCategory.RECEIPT, 7L) }
    }
}
