package com.keepsake.domain.intelligence

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Test

class ReviewFieldTest {

    private val repository = mockk<IntelligenceReviewRepository>(relaxed = true)

    @Test
    fun `confirm reject and uncertain map to their review actions`() = runTest {
        coEvery { repository.reviewField(any(), any(), any(), any(), any()) } returns true
        val useCase = ReviewField(repository, now = { 9L })

        useCase.confirm("d1", "f1")
        useCase.reject("d1", "f1")
        useCase.markUncertain("d1", "f1")

        coVerify { repository.reviewField("d1", "f1", FieldAction.CONFIRM, null, 9L) }
        coVerify { repository.reviewField("d1", "f1", FieldAction.REJECT, null, 9L) }
        coVerify { repository.reviewField("d1", "f1", FieldAction.UNCERTAIN, null, 9L) }
    }

    @Test
    fun `an edit trims the new value and refuses a blank one`() = runTest {
        coEvery { repository.reviewField(any(), any(), any(), any(), any()) } returns true
        val useCase = ReviewField(repository, now = { 9L })

        useCase.edit("d1", "f1", "  1,200.00  ")
        coVerify { repository.reviewField("d1", "f1", FieldAction.EDIT, "1,200.00", 9L) }
        assertFalse(useCase.edit("d1", "f1", "   "))
    }
}
