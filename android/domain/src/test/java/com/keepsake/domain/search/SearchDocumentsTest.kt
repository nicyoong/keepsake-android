package com.keepsake.domain.search

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDocumentsTest {

    @Test
    fun `an empty query never reaches the repository`() = runTest {
        val repository = RecordingRepository()

        val outcome = SearchDocuments(repository)("   ")

        assertEquals(SearchOutcome.EmptyQuery, outcome)
        assertEquals(0, repository.calls)
    }

    @Test
    fun `an invalid query is reported without a database call`() = runTest {
        val repository = RecordingRepository()

        val outcome = SearchDocuments(repository)("-draft")

        assertTrue(outcome is SearchOutcome.Invalid)
        assertEquals(0, repository.calls)
    }

    @Test
    fun `a valid query returns the repository page`() = runTest {
        val expected = SearchPage(emptyList(), next = null, hasMore = false)
        val repository = RecordingRepository(expected)

        val outcome = SearchDocuments(repository)("acme", SearchFilter(tagId = "t1"), limit = 5)

        assertEquals(SearchOutcome.Results(expected), outcome)
        assertEquals("\"acme\"", repository.request?.query?.expression)
        assertEquals("t1", repository.request?.filter?.tagId)
        assertEquals(5, repository.request?.limit)
    }

    @Test
    fun `a database failure becomes a failed outcome`() = runTest {
        val repository = RecordingRepository(failure = IllegalStateException("boom"))

        val outcome = SearchDocuments(repository)("acme")

        assertEquals(SearchOutcome.Failed(SearchDocuments.FAILED), outcome)
    }
}

private class RecordingRepository(
    private val page: SearchPage = SearchPage(emptyList(), null, false),
    private val failure: Exception? = null,
) : SearchRepository {
    var calls = 0
    var request: SearchRequest? = null

    override suspend fun search(request: SearchRequest): SearchPage {
        calls++
        this.request = request
        failure?.let { throw it }
        return page
    }

    override suspend fun reindexDocument(documentId: String): Boolean = true
    override suspend fun removeDocument(documentId: String) = Unit
    override suspend fun rebuild(): IndexReport = IndexReport(0, 0, 0, 0)
    override suspend fun diagnose(): IndexReport = IndexReport(0, 0, 0, 0)
    override suspend fun indexedDocumentCount(): Int = 0
    override suspend fun filterOptions(): SearchFilterOptions = SearchFilterOptions()
}
