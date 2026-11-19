package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
    fun `a chunk keeps its text and offsets`() = runTest {
        documents.upsert(doc("d1"))
        chunks.upsert(TextChunkEntity("c1", "d1", 1, 1, null, "text-1", 10, 20, null))

        val stored = chunks.byId("c1")!!

        assertEquals("text-1", stored.text)
        assertEquals(10, stored.charStart)
        assertEquals(20, stored.charEnd)
        assertEquals(1, stored.page)
    }
}
