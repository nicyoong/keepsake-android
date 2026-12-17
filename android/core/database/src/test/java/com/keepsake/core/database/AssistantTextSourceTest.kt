package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.assistant.KeywordEvidenceQuery
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.search.IndexReport
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchPage
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import com.keepsake.domain.search.SearchSnippet
import com.keepsake.domain.search.SnippetSegment
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantTextSourceTest {
    private class FakeSearch(private val results: List<SearchResult>) : SearchRepository {
        override suspend fun search(request: SearchRequest) = SearchPage(results, null, false)
        override suspend fun reindexDocument(documentId: String) = true
        override suspend fun removeDocument(documentId: String) = Unit
        override suspend fun rebuild() = IndexReport(0,0,0,0)
        override suspend fun diagnose() = IndexReport(0,0,0,0)
        override suspend fun indexedDocumentCount() = results.size
        override suspend fun filterOptions() = SearchFilterOptions()
    }
    @Test
    fun `keyword evidence maps search hits, excludes documents and filters categories`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 2, 0)")
        db.execSQL("INSERT INTO document_analysis (documentId, category, categoryConfidence, categoryMethod, categoryStatus, reviewRequired, issuesJson, extractorVersion, extractionVersion, createdAt, updatedAt) VALUES ('d1', 'INSURANCE', 'HIGH', 'RULE', 'MACHINE', 0, '[]', 'v1', 1, 1, 1)")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val hit = SearchResult("d1", "Policy A", "p.pdf", DocType.PDF, IngestState.READY, SearchSnippet(listOf(SnippetSegment("Clause 4 applies", false))), 3, "c1", SearchCategory.TEXT, -1.0, 100)
        val embedder = com.keepsake.domain.assistant.HashingEmbeddingProvider()
        val source = AssistantTextSource(FakeSearch(listOf(hit)), database.assistantRetrievalDao(), embedder, AssistantAccountScope(database.syncStateDao()))
        val items = source.keyword("acct-a", KeywordEvidenceQuery("clause", setOf(DocumentCategory.INSURANCE), 5), emptySet())
        assertEquals("text:d1:c1", items.single().id)
        assertEquals(2, items.single().documentVersion)
        assertEquals(3, items.single().pageNumber)
        assertTrue(source.keyword("acct-a", KeywordEvidenceQuery("clause", emptySet(), 5), setOf("d1")).isEmpty())
        assertTrue(source.keyword("acct-b", KeywordEvidenceQuery("clause", emptySet(), 5), emptySet()).isEmpty())
        assertTrue(source.keyword("acct-a", KeywordEvidenceQuery("clause", setOf(DocumentCategory.INVOICE), 5), emptySet()).isEmpty())
        db.execSQL("INSERT INTO text_chunks (id, documentId, seq, page, text, charStart, charEnd, createdAt) VALUES ('c1', 'd1', 0, 3, 'Vehicle insurance renewal clause', 0, 30, 1)")
        val vector = kotlinx.coroutines.runBlocking { embedder.embed(listOf("vehicle insurance renewal")).single() }
        database.assistantRetrievalDao().saveEmbeddings(listOf(AssistantEmbeddingEntity("c1", "acct-a", "d1", embedder.modelId, embedder.dimensions, com.keepsake.domain.assistant.EmbeddingVectors.encode(vector), 1)))
        val semantic = source.semantic("acct-a", com.keepsake.domain.assistant.SemanticEvidenceQuery("vehicle insurance renewal", emptySet(), 5), emptySet())
        assertEquals("semantic:d1:c1", semantic.single().id); assertEquals(3, semantic.single().pageNumber)
        assertTrue(source.semantic("acct-b", com.keepsake.domain.assistant.SemanticEvidenceQuery("vehicle", emptySet(), 5), emptySet()).isEmpty())
        assertTrue(source.semantic("acct-a", com.keepsake.domain.assistant.SemanticEvidenceQuery("vehicle", emptySet(), 5), setOf("d1")).isEmpty())
        database.close()
    }
}
