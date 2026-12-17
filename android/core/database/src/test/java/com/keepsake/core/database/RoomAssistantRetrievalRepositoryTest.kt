package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.assistant.FieldEvidenceQuery
import com.keepsake.domain.assistant.HashingEmbeddingProvider
import com.keepsake.domain.search.IndexReport
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchPage
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAssistantRetrievalRepositoryTest {
    private object EmptySearch : SearchRepository {
        override suspend fun search(request: SearchRequest) = SearchPage(emptyList(), null, false)
        override suspend fun reindexDocument(documentId: String) = true
        override suspend fun removeDocument(documentId: String) = Unit
        override suspend fun rebuild() = IndexReport(0, 0, 0, 0)
        override suspend fun diagnose() = IndexReport(0, 0, 0, 0)
        override suspend fun indexedDocumentCount() = 0
        override suspend fun filterOptions() = SearchFilterOptions()
    }
    @Test
    fun `composite retrieval returns grounded evidence for the active account only`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 2, 0)")
        db.execSQL("INSERT INTO document_analysis (documentId, category, categoryConfidence, categoryMethod, categoryStatus, reviewRequired, issuesJson, extractorVersion, extractionVersion, createdAt, updatedAt) VALUES ('d1', 'INSURANCE', 'HIGH', 'RULE', 'MACHINE', 0, '[]', 'v1', 1, 1, 1)")
        db.execSQL("INSERT INTO extracted_fields (id, documentId, fieldName, label, sequence, value, normalizedValue, currency, confidence, method, status, pageNumber, evidenceText, extractionVersion, createdAt, updatedAt) VALUES ('f1', 'd1', 'expiration_date', 'Expiration date', 0, '2026-06-30', '2026-06-30', NULL, 'HIGH', 'RULE', 'CONFIRMED', 2, 'Expires on 2026-06-30', 1, 1, 1)")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val scope = AssistantAccountScope(database.syncStateDao())
        val repository = RoomAssistantRetrievalRepository(
            AssistantStructuredSource(database.assistantRetrievalDao(), scope),
            AssistantTextSource(EmptySearch, database.assistantRetrievalDao(), HashingEmbeddingProvider(), scope),
            AssistantGraphSource(database.assistantGraphDao(), scope),
        )
        val fields = repository.fields("acct-a", FieldEvidenceQuery(fieldNames = setOf("expiration_date")), emptySet())
        assertEquals("field:f1", fields.single().id)
        assertEquals("2026-06-30", fields.single().value)
        assertEquals(1, repository.documents("acct-a", listOf("d1"), emptySet()).size)
        assertTrue(repository.fields("acct-b", FieldEvidenceQuery(fieldNames = setOf("expiration_date")), emptySet()).isEmpty())
        assertTrue(repository.documents("acct-b", listOf("d1"), emptySet()).isEmpty())
        database.close()
    }
}
