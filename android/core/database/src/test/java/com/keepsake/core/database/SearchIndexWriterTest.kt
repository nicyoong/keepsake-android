package com.keepsake.core.database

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
internal class SearchIndexWriterTest {
    private val db = searchDatabase()
    private val writer = SearchIndexWriter(
        db, db.searchIndexDao(), db.documentDao(), db.chunkDao(),
        db.extractedFieldDao(), db.eventDao(),
    )
    private val index get() = db.searchIndexDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `one document writes a text row per chunk and three identity rows`() = runTest {
        db.documentDao().upsert(documentEntity("d1", title = "Lease", name = "lease.pdf"))
        db.chunkDao().upsertAll(
            listOf(
                textChunk("d1", "c1", 1, text = "First page about acme."),
                textChunk("d1", "c2", 2, text = "Second page about acme."),
            ),
        )

        assertTrue(writer.index("d1"))

        assertEquals(5, index.recordCount())
        assertEquals(1, index.indexedDocumentCount())
        assertEquals(2, searchRows("acme").size)
        assertTrue(searchRows("lease").any { it.category == "TITLE" })
        assertTrue(searchRows("lease").any { it.category == "FILENAME" })
    }

    @Test
    fun `indexing the same document twice never duplicates rows`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice."))

        writer.index("d1")
        writer.index("d1")

        assertEquals(4, index.recordCount())
        assertEquals(1, searchRows("acme").size)
    }

    @Test
    fun `metadata indexes fields entities events and tags`() = runTest {
        db.documentDao().upsert(documentEntity("d1", title = "Contract"))
        db.extractedFieldDao().upsertAll(listOf(field("d1", "vendor", "Globex")))
        db.entityDao().upsert(entity("e1", "PERSON", "Jane Doe"))
        db.documentEntityDao().upsert(DocumentEntityRelation("d1", "e1", 1, 1f, 1_000L))
        db.eventDao().upsert(event("d1", "Renewal").copy(category = "POLICY_RENEWAL"))
        db.tagDao().insert(TagEntity("t1", "Finance", "finance", 1_000L, 1_000L, null, "LOCAL", 1L))
        db.tagDao().link(DocumentTagCrossRef("d1", "t1", 1_000L))

        writer.index("d1")

        assertEquals("d1", searchRows("globex").single().documentId)
        assertEquals("d1", searchRows("jane").single().documentId)
        assertEquals("d1", searchRows("renewal").single().documentId)
        assertEquals("d1", searchRows("policy").single().documentId)
        assertEquals("d1", searchRows("finance").single().documentId)
    }

    @Test
    fun `a rejected field is not indexed`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.extractedFieldDao().upsertAll(
            listOf(field("d1", "vendor", "Globex").copy(status = "REJECTED")),
        )

        writer.index("d1")

        assertEquals(0, searchRows("globex").size)
    }

    @Test
    fun `a tombstoned document is removed from the index`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.chunkDao().upsert(textChunk("d1", text = "Acme invoice."))
        writer.index("d1")

        db.documentDao().upsert(documentEntity("d1", deletedAt = 9_000L))
        writer.index("d1")

        assertEquals(0, index.recordCount())
        assertEquals(0, index.missingDocumentCount())
        assertEquals(0, searchRows("acme").size)
    }

    @Test
    fun `an unknown document is not indexed`() = runTest {
        assertFalse(writer.index("missing"))
        assertEquals(0, index.recordCount())
    }

    @Test
    fun `removal drops every row of a document`() = runTest {
        db.documentDao().upsertAll(listOf(documentEntity("d1"), documentEntity("d2")))
        db.chunkDao().upsertAll(
            listOf(textChunk("d1", text = "Acme one."), textChunk("d2", text = "Acme two.")),
        )
        writer.index("d1")
        writer.index("d2")

        writer.remove("d1")

        assertEquals(listOf("d2"), searchRows("acme").map { it.documentId })
    }

    private suspend fun searchRows(term: String): List<SearchRow> =
        index.page(SearchQueryBuilder.page(request(term), 20))

    private fun request(term: String) = com.keepsake.domain.search.SearchRequest(
        com.keepsake.domain.search.SearchQueryParser.parse(term)
            as com.keepsake.domain.search.ParsedSearchQuery.Valid,
    )
}
