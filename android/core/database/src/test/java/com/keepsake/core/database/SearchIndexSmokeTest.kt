package com.keepsake.core.database

import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchIndexSmokeTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val repository = RoomSearchRepository(
        index,
        SearchIndexWriter(
            db,
            index,
            db.documentDao(),
            db.chunkDao(),
            db.extractedFieldDao(),
            db.eventDao(),
        ),
    )

    @After
    fun tearDown() = db.close()

    @Test
    fun `indexed text is found with a snippet and its page`() = runTest {
        db.documentDao().upsert(documentEntity("d1", title = "Supplier contract"))
        db.chunkDao().upsert(
            textChunk("d1", page = 3, text = "Payment terms with Acme Corp are net thirty days."),
        )

        assertTrue(repository.reindexDocument("d1"))
        val result = search("acme")

        assertEquals(1, result.size)
        assertEquals("d1", result.single().documentId)
        assertEquals(3, result.single().page)
        assertEquals(SearchCategory.TEXT, result.single().category)
        assertTrue(result.single().snippet.hasHighlight)
        assertTrue(result.single().snippet.plainText.contains("Acme Corp"))
    }

    @Test
    fun `an exact phrase only matches adjacent words`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme signed the contract for supplies today."))

        repository.reindexDocument("d1")

        assertEquals(1, search("\"acme signed\"").size)
        assertEquals(0, search("\"acme contract\"").size)
    }

    @Test
    fun `a prefix query matches the start of a word`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Invoice number 4471 is overdue."))

        repository.reindexDocument("d1")

        assertEquals(1, search("invo*").size)
        assertEquals(0, search("voic*").size)
    }

    private suspend fun search(query: String): List<SearchResult> {
        val parsed = SearchQueryParser.parse(query) as ParsedSearchQuery.Valid
        return repository.search(SearchRequest(parsed)).results
    }
}
