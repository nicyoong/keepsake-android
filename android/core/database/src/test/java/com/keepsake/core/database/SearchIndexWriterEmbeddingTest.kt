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
        database.documentDao().upsert(documentEntity("d1", title = "Policy A"))
        database.chunkDao().upsert(textChunk("d1", "c1", 1, text = "Insurance policy renewal text"))
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val writer = SearchIndexWriter(database, database.searchIndexDao(), database.documentDao(), database.chunkDao(), database.extractedFieldDao(), database.eventDao())
        assertTrue(writer.index("d1"))
        val rows = database.assistantRetrievalDao().embeddings(HashingEmbeddingProvider.CURRENT_MODEL_ID, 10)
        assertEquals(listOf("c1"), rows.map { it.chunkId })
        database.documentDao().softDelete("d1", 200L, "LOCAL")
        assertTrue(writer.index("d1"))
        assertTrue(database.assistantRetrievalDao().embeddings(HashingEmbeddingProvider.CURRENT_MODEL_ID, 10).isEmpty())
        database.close()
    }
}
