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
internal class DocumentLibraryQueryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val dao get() = db.documentDao()

    @After
    fun tearDown() = db.close()

    private suspend fun seedSortable() {
        dao.upsertAll(
            listOf(
                doc("d1", 1L).copy(title = "Beta", fileSize = 300L),
                doc("d2", 2L).copy(title = "alpha", fileSize = 100L),
                doc("d3", 3L).copy(title = "Gamma", fileSize = 200L),
            ),
        )
    }

    private suspend fun page(sort: String, limit: Int = 10, offset: Int = 0) =
        dao.observeLibraryPage(sort, limit, offset).first().map { it.id }

    @Test
    fun `library pages honour every sort order`() = runTest {
        seedSortable()

        assertEquals(listOf("d3", "d2", "d1"), page("RECENT"))
        assertEquals(listOf("d1", "d2", "d3"), page("OLDEST"))
        assertEquals(listOf("d2", "d1", "d3"), page("NAME_ASC"))
        assertEquals(listOf("d3", "d1", "d2"), page("NAME_DESC"))
        assertEquals(listOf("d1", "d3", "d2"), page("LARGEST"))
        assertEquals(listOf("d2", "d3", "d1"), page("SMALLEST"))
    }

    @Test
    fun `library pages are sliced by limit and offset and hide tombstones`() = runTest {
        seedSortable()
        dao.softDelete("d2", 9_000L, "PENDING")

        assertEquals(listOf("d3", "d1"), page("RECENT", limit = 2))
        assertEquals(listOf("d1"), page("RECENT", limit = 1, offset = 1))
        assertEquals(emptyList<String>(), page("RECENT", limit = 1, offset = 2))
    }
}
