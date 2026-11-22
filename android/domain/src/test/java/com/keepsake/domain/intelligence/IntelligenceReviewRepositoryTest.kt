package com.keepsake.domain.intelligence

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceReviewRepositoryTest {

    private class FakeReview : IntelligenceReviewRepository {
        var reviewed: Pair<String, FieldAction>? = null
        var category: DocumentCategory? = null
        override suspend fun reviewField(
            documentId: String,
            fieldId: String,
            action: FieldAction,
            value: String?,
            at: Long,
        ): Boolean {
            reviewed = fieldId to action
            return true
        }
        override suspend fun correctCategory(
            documentId: String,
            category: DocumentCategory,
            at: Long,
        ): Boolean {
            this.category = category
            return true
        }
    }

    @Test
    fun `review actions and category corrections are stored`() = runTest {
        val repository = FakeReview()
        assertTrue(repository.reviewField("d1", "f1", FieldAction.CONFIRM, at = 2L))
        assertTrue(repository.correctCategory("d1", DocumentCategory.RECEIPT, 3L))
        assertEquals("f1" to FieldAction.CONFIRM, repository.reviewed)
        assertEquals(DocumentCategory.RECEIPT, repository.category)
    }
}
