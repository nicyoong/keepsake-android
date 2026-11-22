package com.keepsake.core.database

import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Repeatable local benchmark over a synthetic archive. It runs on the bundled
 * SQLite build with FTS5, the same engine the app uses, and prints its
 * measurements so they can be recorded in docs/SEARCH.md. The assertions are
 * ceilings, not targets: they catch a regression that makes search unusable.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SearchBenchmarkTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `measure indexing query pagination and rebuild`() = runTest {
        seedDocuments()

        val indexStart = System.nanoTime()
        DOCUMENTS.forEach { writer.index(it) }
        val indexMillis = (System.nanoTime() - indexStart) / 1_000_000

        val queries = listOf("invoice", "\"renewal notice\"", "acme*", "vendor -draft")
        val queryStart = System.nanoTime()
        repeat(5) { queries.forEach { search(it) } }
        val averageQueryMillis = ((System.nanoTime() - queryStart) / 1_000_000) / (5 * queries.size)

        val pageStart = System.nanoTime()
        var cursor: com.keepsake.domain.search.SearchCursor? = null
        var pages = 0
        do {
            val page = repository.search(
                SearchRequest(
                    SearchQueryParser.parse("invoice") as ParsedSearchQuery.Valid,
                    limit = PAGE_SIZE,
                    cursor = cursor,
                ),
            )
            cursor = page.next
            pages++
        } while (page.hasMore && pages < 20)
        val pageMillis = (System.nanoTime() - pageStart) / 1_000_000

        val rebuildStart = System.nanoTime()
        repository.rebuild()
        val rebuildMillis = (System.nanoTime() - rebuildStart) / 1_000_000

        println(
            "SEARCH BENCHMARK documents=${DOCUMENTS.size} chunks=${DOCUMENTS.size * CHUNKS} " +
                "indexMs=$indexMillis averageQueryMs=$averageQueryMillis " +
                "pages=$pages pageMs=$pageMillis rebuildMs=$rebuildMillis " +
                "records=${index.recordCount()}",
        )
        assertTrue("indexing took $indexMillis ms", indexMillis < 120_000)
        assertTrue("average query took $averageQueryMillis ms", averageQueryMillis < 1_000)
        assertTrue("rebuild took $rebuildMillis ms", rebuildMillis < 120_000)
        assertTrue(index.recordCount() > DOCUMENTS.size)
    }

    private suspend fun search(query: String) {
        repository.search(
            SearchRequest(SearchQueryParser.parse(query) as ParsedSearchQuery.Valid, limit = PAGE_SIZE),
        )
    }

    private suspend fun seedDocuments() {
        DOCUMENTS.chunked(50).forEach { batch ->
            db.documentDao().upsertAll(
                batch.mapIndexed { offset, id ->
                    documentEntity(id, title = "Invoice $id", name = "$id.pdf", createdAt = 1_000L + offset)
                },
            )
            db.chunkDao().upsertAll(
                batch.flatMap { id ->
                    (1..CHUNKS).map { seq ->
                        textChunk(
                            id,
                            id = "$id-c$seq",
                            seq = seq,
                            page = seq,
                            text = "Invoice $id page $seq for Acme Supplies. " +
                                "Renewal notice due on the fifth. Vendor Globex. Amount 1250.00.",
                        )
                    }
                },
            )
        }
    }

    companion object {
        const val DOCUMENTS_COUNT = 1_000
        const val CHUNKS = 3
        const val PAGE_SIZE = 20
        val DOCUMENTS = (1..DOCUMENTS_COUNT).map { "doc-$it" }
    }
}
