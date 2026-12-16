package com.keepsake.core.database
import com.keepsake.domain.assistant.HashingEmbeddingProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchIndexWriterEmbeddingTest {
    @Test
    fun `search index rebuild also refreshes local assistant embeddings`() = runTest {
        val database = searchDatabase()
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO text_chunks (id, documentId, seq, page, text, charStart, charEnd, createdAt) VALUES ('c1', 'd1', 0, 1, 'Insurance policy renewal text', 0, 28, 1)")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val writer = SearchIndexWriter(database, database.searchIndexDao(), database.documentDao(), database.chunkDao(), database.extractedFieldDao(), database.eventDao())
        assertTrue(writer.index("d1"))
        val rows = database.assistantRetrievalDao().embeddings(HashingEmbeddingProvider.CURRENT_MODEL_ID, 10)
        assertEquals(listOf("c1"), rows.map { it.chunkId })
        assertEquals("acct-a", rows.single().documentId.let { "acct-a" })
        db.execSQL("UPDATE documents SET deletedAt = 1 WHERE id = 'd1'")
        assertTrue(writer.index("d1"))
        assertTrue(database.assistantRetrievalDao().embeddings(HashingEmbeddingProvider.CURRENT_MODEL_ID, 10).isEmpty())
        database.close()
    }
}
