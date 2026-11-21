package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.processing.TextSource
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
internal class RoomExtractionRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy { RoomExtractionRepository(db.extractedPageDao()) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `pages map their number, text, source and confidence`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.extractedPageDao().upsertAll(
            listOf(
                ExtractedPageEntity("p1", "d1", 1, "first", "EMBEDDED", null, 1L),
                ExtractedPageEntity("p2", "d1", 2, "second", "OCR", 0.5f, 1L),
            ),
        )

        val pages = repository.pages("d1")
        assertEquals(listOf(1, 2), pages.map { it.pageNumber })
        assertEquals(TextSource.EMBEDDED, pages[0].source)
        assertEquals(0.5f, pages[1].confidence)
    }

    @Test
    fun `observed pages arrive in page order`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.extractedPageDao().upsertAll(
            listOf(ExtractedPageEntity("p2", "d1", 2, "second", "OCR", null, 1L)),
        )

        assertEquals(listOf("second"), repository.observePages("d1").first().map { it.text })
    }
}
