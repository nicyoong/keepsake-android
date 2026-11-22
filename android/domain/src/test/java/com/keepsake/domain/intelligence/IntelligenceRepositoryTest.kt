package com.keepsake.domain.intelligence

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceRepositoryTest {

    private class FakeRepository : IntelligenceRepository {
        var published: DocumentIntelligence? = null
        var failure: Pair<Int, String>? = null
        override fun observe(documentId: String): Flow<DocumentIntelligence?> =
            flowOf(published.takeIf { it?.documentId == documentId })
        override suspend fun latestVersion(documentId: String): Int = published?.extractionVersion ?: 0
        override suspend fun publish(result: DocumentIntelligence): Boolean {
            published = result
            return true
        }
        override suspend fun recordFailure(
            documentId: String,
            version: Int,
            extractorVersion: String,
            error: String,
            at: Long,
        ): Boolean {
            failure = version to error
            return true
        }
    }

    @Test
    fun `a result is published and observed under its version`() = runTest {
        val repository = FakeRepository()
        val result = DocumentIntelligence(
            "d1", DocumentCategory.INVOICE, Confidence.HIGH, ExtractionMethod.RULE,
            extractorVersion = "intelligence-1", extractionVersion = 3, updatedAt = 1L,
        )
        assertTrue(repository.publish(result))
        assertEquals(result, repository.observe("d1").first())
        assertEquals(3, repository.latestVersion("d1"))
    }

    @Test
    fun `a failure is recorded without replacing the published result`() = runTest {
        val repository = FakeRepository()
        repository.recordFailure("d1", 2, "intelligence-1", "NO_TEXT", 5L)
        assertEquals(2 to "NO_TEXT", repository.failure)
        assertEquals(null, repository.published)
    }
}
