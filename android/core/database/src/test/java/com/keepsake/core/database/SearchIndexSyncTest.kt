package com.keepsake.core.database

import com.keepsake.domain.intelligence.FieldAction
import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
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
internal class SearchIndexSyncTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val documents = LocalDocumentRepository(
        db, db.documentDao(),
        SyncChangeRecorder(db.documentDao(), RoomSyncOutboxRepository(db.syncOperationDao())),
        writer,
    )
    private val tags = RoomTagRepository(db, db.tagDao(), writer)
    private val reviews = RoomIntelligenceReviewRepository(
        db.documentAnalysisDao(), db.extractedFieldDao(), writer,
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `renaming a document reindexes its title`() = runTest {
        seed()
        assertEquals(listOf("d1"), ids("original"))

        documents.updateMetadata("d1", "Renamed lease", null, 9_000L)

        assertEquals(emptyList<String>(), ids("original"))
        assertEquals(listOf("d1"), ids("renamed"))
    }

    @Test
    fun `soft deleting a document removes it from search`() = runTest {
        seed()

        documents.softDelete("d1", 9_000L)

        assertEquals(emptyList<String>(), ids("acme"))
        assertEquals(0, index.recordCount())
    }

    @Test
    fun `bulk soft delete removes every affected document`() = runTest {
        db.documentDao().upsertAll(listOf(documentEntity("d1"), documentEntity("d2")))
        db.chunkDao().upsertAll(
            listOf(textChunk("d1", text = "Acme one."), textChunk("d2", text = "Acme two.")),
        )
        writer.index("d1")
        writer.index("d2")

        documents.softDeleteMany(listOf("d1", "d2"), 9_000L)

        assertEquals(0, index.recordCount())
    }

    @Test
    fun `applying a tag makes it searchable`() = runTest {
        seed()
        db.tagDao().insert(TagEntity("t1", "Finance", "finance", 1L, 1L, null, "LOCAL", 1L))

        tags.applyTag("d1", "t1", 9_000L)

        assertEquals(listOf("d1"), ids("finance"))
        tags.removeTag("d1", "t1")
        assertEquals(emptyList<String>(), ids("finance"))
    }

    @Test
    fun `editing a field value reindexes the metadata`() = runTest {
        seed()
        db.extractedFieldDao().upsertAll(listOf(field("d1", "vendor", "Globex")))
        writer.index("d1")
        assertEquals(listOf("d1"), ids("globex"))

        reviews.reviewField("d1", "d1:vendor", FieldAction.EDIT, "Zephyr", 9_000L)

        assertEquals(listOf("d1"), ids("zephyr"))
        assertTrue(ids("globex").isEmpty())
    }

    private suspend fun seed() {
        db.documentDao().upsert(documentEntity("d1", title = "Original"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice text."))
        writer.index("d1")
    }

    private suspend fun ids(term: String) = repository.search(
        SearchRequest(SearchQueryParser.parse(term) as ParsedSearchQuery.Valid),
    ).results.map { it.documentId }
}
