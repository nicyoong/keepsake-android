package com.keepsake.core.database

import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SearchRankingTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `a title match outranks a body match`() = runTest {
        indexDocument("d1", "Acme", "Unrelated body text.")
        indexDocument("d2", "Unrelated", "A body that mentions acme once.")

        assertEquals(listOf("d1", "d2"), search("acme").map { it.documentId })
    }

    @Test
    fun `an exact phrase only matches adjacent words`() = runTest {
        indexDocument("d1", "Report", "The acme supplier agreement was signed.")
        indexDocument("d2", "Notes", "Acme sent a supplier list and then an agreement.")
        assertEquals(listOf("d1"), search("\"acme supplier\"").map { it.documentId })

        indexDocument("d3", "Copy", "Another acme supplier agreement.")
        assertEquals(
            listOf("d1", "d3"),
            search("\"acme supplier\"").map { it.documentId }.sorted(),
        )
    }

    @Test
    fun `deterministic ordering breaks ties by row id`() = runTest {
        indexDocument("d1", "One", "Acme identical text.")
        indexDocument("d2", "Two", "Acme identical text.")

        val first = search("acme").map { it.documentId }
        val second = search("acme").map { it.documentId }

        assertEquals(first, second)
        assertEquals(listOf("d1", "d2"), first)
    }

    @Test
    fun `a result carries the ranking score and category`() = runTest {
        indexDocument("d1", "Acme invoice", "Body text.")

        val result = search("acme").single()

        assertEquals("TITLE", result.category.name)
        assertEquals(true, result.score < 0.0)
        assertEquals(true, result.snippet.hasHighlight)
    }

    @Test
    fun `a body result points at its page and chunk`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", "c9", 4, page = 7, text = "Acme supplies paper."))
        writer.index("d1")

        val result = search("acme").single()

        assertEquals(7, result.page)
        assertEquals("c9", result.chunkId)
        assertEquals("TEXT", result.category.name)
    }

    private suspend fun indexDocument(id: String, title: String, text: String) {
        db.documentDao().upsert(documentEntity(id, title = title, name = "$id.pdf"))
        db.chunkDao().upsert(textChunk(id, "$id-c1", 1, page = 1, text = text))
        writer.index(id)
    }

    private suspend fun search(query: String): List<SearchResult> {
        val parsed = SearchQueryParser.parse(query) as ParsedSearchQuery.Valid
        return repository.search(SearchRequest(parsed)).results
    }
}
