package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.assistant.HashingEmbeddingProvider
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantEmbeddingIndexerTest {
    private fun doc(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String) = db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('$id', 'h$id', '$id.pdf', '$id', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
    private fun category(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String, cat: String) = db.execSQL("INSERT INTO document_analysis (documentId, category, categoryConfidence, categoryMethod, categoryStatus, reviewRequired, issuesJson, extractorVersion, extractionVersion, createdAt, updatedAt) VALUES ('$id', '$cat', 'HIGH', 'RULE', 'MACHINE', 0, '[]', 'v1', 1, 1, 1)")
    private fun chunk(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String, doc: String) = db.execSQL("INSERT INTO text_chunks (id, documentId, seq, page, text, charStart, charEnd, createdAt) VALUES ('$id', '$doc', 0, 1, 'Insurance policy renewal text', 0, 28, 1)")
    @Test
    fun `indexer embeds active chunks, skips sensitive categories and replaces old models`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        doc(db, "d1"); category(db, "d1", "INSURANCE"); chunk(db, "c1", "d1")
        doc(db, "d2"); category(db, "d2", "MEDICAL"); chunk(db, "c2", "d2")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        database.assistantRetrievalDao().saveEmbeddings(listOf(AssistantEmbeddingEntity("c9", "acct-a", "d9", "old-model", 64, "[1.0]", 1)))
        val provider = HashingEmbeddingProvider()
        val indexer = AssistantEmbeddingIndexer(database, provider) { 5L }
        assertEquals(0, indexer.reindex("acct-b"))
        assertEquals(1, indexer.reindex("acct-a"))
        val rows = database.assistantRetrievalDao().embeddings(provider.modelId, 10)
        assertEquals(listOf("c1"), rows.map { it.chunkId })
        assertTrue(database.assistantRetrievalDao().embeddingModels() == listOf(provider.modelId))
        val rows2 = database.assistantRetrievalDao().embeddings(provider.modelId, 10)
        assertEquals(provider.dimensions, com.keepsake.domain.assistant.EmbeddingVectors.decode(rows2.single().vectorJson)!!.size)
        database.openHelper.writableDatabase.execSQL("UPDATE documents SET deletedAt = 1 WHERE id = 'd1'")
        assertEquals(0, indexer.reindexDocument("acct-a", "d1"))
        assertTrue(database.assistantRetrievalDao().embeddings(provider.modelId, 10).isEmpty())
        database.close()
    }
}
