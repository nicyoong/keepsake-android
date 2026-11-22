package com.keepsake.core.database

import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SearchPaginationTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `pages cover every document once in a stable order`() = runTest {
        (1..5).forEach { id ->
            db.documentDao().upsert(documentEntity("d$id", title = "Acme $id"))
            writer.index("d$id")
        }

        val first = page(null, 2)
        val second = page(first.next, 2)
        val third = page(second.next, 2)
        val all = first.results + second.results + third.results

        assertTrue(first.hasMore)
        assertTrue(second.hasMore)
        assertFalse(third.hasMore)
        assertEquals(5, all.size)
        assertEquals(all.map { it.documentId }.distinct(), all.map { it.documentId })
    }

    @Test
    fun `a page returns the requested size or everything that is left`() = runTest {
        repeat(3) { id ->
            db.documentDao().upsert(documentEntity("d$id", title = "Acme $id"))
            writer.index("d$id")
        }

        assertEquals(3, page(null, 10).results.size)
        assertFalse(page(null, 10).hasMore)
    }

    @Test
    fun `an index change between pages never repeats a result`() = runTest {
        (1..4).forEach { id ->
            db.documentDao().upsert(documentEntity("d$id", title = "Acme $id"))
            writer.index("d$id")
        }
        val first = page(null, 2)

        db.documentDao().upsert(documentEntity("late", title = "Acme late"))
        writer.index("late")
        val second = page(first.next, 10)

        val ids = (first.results + second.results).map { it.documentId }
        assertEquals(ids.distinct(), ids)
        assertFalse(second.results.any { it.documentId in first.results.map { r -> r.documentId } })
    }

    @Test
    fun `an empty index returns an empty page`() = runTest {
        assertTrue(page(null, 5).results.isEmpty())
    }

    private suspend fun page(next: com.keepsake.domain.search.SearchCursor?, limit: Int) = repository.search(
        SearchRequest(
            SearchQueryParser.parse("acme") as ParsedSearchQuery.Valid,
            limit = limit,
            cursor = next,
        ),
    )
}
