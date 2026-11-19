package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class TextChunkDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val documents get() = db.documentDao()
    private val chunks get() = db.chunkDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a chunk keeps its text, offsets and document`() = runTest {
        documents.upsert(doc("d1"))
        chunks.upsert(chunk("c1", 1))

        val stored = chunks.byId("c1")!!

        assertEquals("text-1", stored.text)
        assertEquals(10, stored.charStart)
        assertEquals(20, stored.charEnd)
        assertEquals(1, stored.page)
        assertEquals(1_000L, stored.createdAt)
    }

    @Test
    fun `chunks are observed in sequence order`() = runTest {
        documents.upsert(doc("d1"))
        chunks.upsertAll(listOf(chunk("c2", 2), chunk("c1", 1)))

        assertEquals(listOf("c1", "c2"), chunks.observeByDocument("d1").first().map { it.id })
    }

    @Test
    fun `deleting a document removes its chunks`() = runTest {
        documents.upsert(doc("d1"))
        chunks.upsert(chunk("c1", 1))

        documents.delete("d1")

        assertEquals(0, chunks.count("d1"))
    }
}

private fun chunk(id: String, seq: Int) = TextChunkEntity(
    id = id,
    documentId = "d1",
    seq = seq,
    page = 1,
    section = null,
    text = "text-$seq",
    charStart = 10,
    charEnd = 20,
    embeddingModel = null,
    createdAt = 1_000L,
)
