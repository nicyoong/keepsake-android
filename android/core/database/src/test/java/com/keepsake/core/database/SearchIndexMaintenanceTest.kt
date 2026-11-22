package com.keepsake.core.database

import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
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
internal class SearchIndexMaintenanceTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `diagnose reports an unindexed document`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice."))

        val report = repository.diagnose()

        assertFalse(report.isConsistent)
        assertEquals(1, report.missingDocuments)
    }

    @Test
    fun `rebuilding indexes every active document and skips tombstones`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.documentDao().upsert(documentEntity("d2", deletedAt = 5L))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice."))

        val report = repository.rebuild()

        assertTrue(report.isConsistent)
        assertEquals(4, report.indexedRecords)
        assertEquals(listOf("d1"), searchIds())
    }

    @Test
    fun `rebuilding twice never duplicates rows`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice."))

        repository.rebuild()
        val report = repository.rebuild()

        assertEquals(4, report.indexedRecords)
        assertEquals(listOf("d1"), searchIds())
    }

    @Test
    fun `repair removes orphan rows and indexes missing documents`() = runTest {
        db.documentDao().upsert(documentEntity("gone"))
        db.chunkDao().upsert(textChunk("gone", text = "Acme orphan."))
        writer.index("gone")
        db.documentDao().delete("gone")
        db.documentDao().upsert(documentEntity("new"))
        db.chunkDao().upsert(textChunk("new", text = "Acme new."))

        val before = repository.diagnose()
        val after = repository.diagnose()
        assertTrue(before.orphanRecords > 0)
        assertEquals(before, after)

        writer.repair()

        val report = repository.diagnose()
        assertTrue(report.isConsistent)
        assertEquals(listOf("new"), searchIds())
    }

    @Test
    fun `the indexed document count reflects distinct documents`() = runTest {
        db.documentDao().upsertAll(listOf(documentEntity("d1"), documentEntity("d2")))
        db.chunkDao().upsertAll(
            listOf(textChunk("d1", text = "Acme one."), textChunk("d2", text = "Acme two.")),
        )
        writer.index("d1")
        writer.index("d2")

        assertEquals(2, repository.indexedDocumentCount())
    }

    private suspend fun searchIds() = repository.search(
        SearchRequest(SearchQueryParser.parse("acme") as ParsedSearchQuery.Valid),
    ).results.map { it.documentId }
}
