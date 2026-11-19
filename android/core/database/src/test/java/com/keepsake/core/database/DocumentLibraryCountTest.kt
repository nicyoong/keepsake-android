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
internal class DocumentLibraryCountTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val dao get() = db.documentDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `count follows the same filters as the page`() = runTest {
        dao.upsertAll(
            listOf(
                doc("d1", 1L).copy(type = "PDF"),
                doc("d2", 2L).copy(type = "IMG"),
                doc("d3", 3L).copy(type = "PDF", deletedAt = 9_000L),
            ),
        )

        assertEquals(2, dao.observeLibraryCount(null, null, null, null, null).first())
        assertEquals(1, dao.observeLibraryCount(null, "PDF", null, null, null).first())
        assertEquals(0, dao.observeLibraryCount(null, "IMG", "FAILED", null, null).first())
    }

    @Test
    fun `bulk delete tombstones each live document once`() = runTest {
        dao.upsertAll(listOf(doc("d1"), doc("d2"), doc("d3")))

        assertEquals(2, dao.softDeleteMany(listOf("d1", "d2", "missing"), 9_000L, "PENDING"))

        val remaining = dao.observeLibraryPage(null, null, null, null, null, "RECENT", 10, 0)
            .first().map { it.id }
        assertEquals(listOf("d3"), remaining)
        assertEquals(9_000L, dao.byId("d1")!!.deletedAt)
        assertEquals(2L, dao.byId("d1")!!.version)
        assertEquals(0, dao.softDeleteMany(listOf("d1"), 9_000L, "PENDING"))
    }
}
