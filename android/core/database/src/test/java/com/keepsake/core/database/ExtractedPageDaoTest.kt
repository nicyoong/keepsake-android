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
internal class ExtractedPageDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val pages get() = db.extractedPageDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `pages are read in page order with their source`() = runTest {
        db.documentDao().upsert(doc("d1"))
        pages.upsertAll(listOf(page("p2", 2, "second"), page("p1", 1, "first")))

        val stored = pages.observeByDocument("d1").first()

        assertEquals(listOf("first", "second"), stored.map { it.text })
        assertEquals("OCR", stored[1].source)
        assertEquals(0.75f, stored[1].confidence)
        assertEquals(1_000L, stored[0].createdAt)
    }

    @Test
    fun `a page number is stored once per document`() = runTest {
        db.documentDao().upsert(doc("d1"))
        pages.upsertAll(listOf(page("p1", 1, "first")))
        pages.upsertAll(listOf(page("p1", 1, "replaced")))

        assertEquals(1, pages.count("d1"))
        assertEquals("replaced", pages.byDocument("d1").single().text)
    }

    @Test
    fun `deleting a document removes its pages`() = runTest {
        db.documentDao().upsert(doc("d1"))
        pages.upsertAll(listOf(page("p1", 1, "first")))

        db.documentDao().delete("d1")

        assertEquals(0, pages.count("d1"))
    }
}

private fun page(id: String, number: Int, text: String) = ExtractedPageEntity(
    id = id,
    documentId = "d1",
    pageNumber = number,
    text = text,
    source = "OCR",
    confidence = 0.75f,
    createdAt = 1_000L,
)
