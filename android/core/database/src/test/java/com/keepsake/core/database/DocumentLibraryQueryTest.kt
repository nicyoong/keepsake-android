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

    private suspend fun page(
        sort: String = "RECENT",
        limit: Int = 10,
        offset: Int = 0,
        search: String? = null,
        type: String? = null,
        state: String? = null,
        createdFrom: Long? = null,
        tagId: String? = null,
    ) = dao.observeLibraryPage(search, type, state, createdFrom, tagId, sort, limit, offset)
        .first().map { it.id }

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

        assertEquals(listOf("d3", "d1"), page(limit = 2))
        assertEquals(listOf("d1"), page(limit = 1, offset = 1))
        assertEquals(emptyList<String>(), page(limit = 1, offset = 2))
    }

    @Test
    fun `filters narrow the page by type, state, date and tag`() = runTest {
        dao.upsertAll(
            listOf(
                doc("d1", 1L).copy(type = "PDF", state = "READY"),
                doc("d2", 2L).copy(type = "IMG", state = "READY"),
                doc("d3", 3L).copy(type = "PDF", state = "FAILED"),
            ),
        )
        db.tagDao().insert(tag("t1", "Lease", "lease"))
        db.tagDao().link(DocumentTagCrossRef("d2", "t1", 1L))

        assertEquals(listOf("d3", "d1"), page(type = "PDF"))
        assertEquals(listOf("d3"), page(type = "PDF", state = "FAILED"))
        assertEquals(listOf("d2"), page(tagId = "t1"))
        assertEquals(listOf("d3", "d2"), page(createdFrom = 2L))
    }

    @Test
    fun `search matches title or name and escapes user wildcards`() = runTest {
        dao.upsertAll(
            listOf(
                doc("d1").copy(title = "Lease 2024"),
                doc("d2").copy(title = "Invoice", name = "receipt.pdf"),
                doc("d3").copy(title = "100% done"),
            ),
        )

        assertEquals(listOf("d1"), page(search = likePattern("lease")))
        assertEquals(listOf("d2"), page(search = likePattern("RECEIPT")))
        assertEquals(listOf("d3"), page(search = likePattern("100%")))
        assertEquals(emptyList<String>(), page(search = likePattern("100 done")))
    }

    @Test
    fun `search patterns escape percent, underscore and backslash`() {
        assertEquals("%100\\% done%", likePattern("100% done"))
        assertEquals("%a\\_b%", likePattern("a_b"))
        assertEquals("%a\\\\b%", likePattern("a\\b"))
    }
}
