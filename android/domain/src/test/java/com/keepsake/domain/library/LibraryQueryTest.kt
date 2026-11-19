package com.keepsake.domain.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryQueryTest {

    @Test
    fun `date windows measure backwards from the given instant`() {
        assertNull(LibraryDateRange.ANY.startFrom(10_000_000L))
        assertEquals(10_000_000L - LibraryDateRange.WEEK_MS, LibraryDateRange.LAST_WEEK.startFrom(10_000_000L))
        assertEquals(10_000_000L - LibraryDateRange.MONTH_MS, LibraryDateRange.LAST_MONTH.startFrom(10_000_000L))
        assertEquals(10_000_000L - LibraryDateRange.YEAR_MS, LibraryDateRange.LAST_YEAR.startFrom(10_000_000L))
    }

    @Test
    fun `a filter knows when it narrows the library`() {
        assertFalse(LibraryFilter().isActive)
        assertEquals(0, LibraryFilter().activeCount)

        val filter = LibraryFilter(type = DocType.PDF, state = IngestState.READY)
        assertTrue(filter.isActive)
        assertEquals(2, filter.activeCount)

        assertTrue(LibraryFilter(dateRange = LibraryDateRange.LAST_MONTH).isActive)
        assertTrue(LibraryFilter(tagId = "t1").isActive)
    }

    @Test
    fun `a query binds trimmed search and enum names`() {
        val query = LibraryQuery(
            search = "  lease ",
            sort = LibrarySort.NAME_ASC,
            filter = LibraryFilter(
                type = DocType.PDF,
                state = IngestState.READY,
                dateRange = LibraryDateRange.LAST_WEEK,
            ),
        )

        val binding = query.binding(now = 1_000_000_000L)

        assertEquals("lease", binding.search)
        assertEquals("PDF", binding.type)
        assertEquals("READY", binding.state)
        assertEquals("NAME_ASC", binding.sort)
        assertEquals(1_000_000_000L - LibraryDateRange.WEEK_MS, binding.createdFrom)
        assertNull(binding.tagId)
    }

    @Test
    fun `blank search and default filters bind to nulls`() {
        val binding = LibraryQuery(search = "   ").binding(now = 5L)

        assertNull(binding.search)
        assertNull(binding.type)
        assertNull(binding.state)
        assertNull(binding.createdFrom)
        assertNull(binding.tagId)
        assertEquals("RECENT", binding.sort)
    }

    @Test
    fun `each sort orders documents as its name promises`() {
        val documents = listOf(
            document("b", title = "Beta", createdAt = 2L, size = 300L),
            document("a", title = "alpha", createdAt = 3L, size = 100L),
            document("c", title = "Gamma", createdAt = 1L, size = 200L),
        )

        assertEquals(listOf("a", "b", "c"), documents.sortedWith(LibrarySort.NAME_ASC.comparator()).map { it.id })
        assertEquals(listOf("c", "b", "a"), documents.sortedWith(LibrarySort.NAME_DESC.comparator()).map { it.id })
        assertEquals(listOf("b", "c", "a"), documents.sortedWith(LibrarySort.LARGEST.comparator()).map { it.id })
        assertEquals(listOf("a", "c", "b"), documents.sortedWith(LibrarySort.SMALLEST.comparator()).map { it.id })
        assertEquals(listOf("a", "b", "c"), documents.sortedWith(LibrarySort.RECENT.comparator()).map { it.id })
        assertEquals(listOf("c", "b", "a"), documents.sortedWith(LibrarySort.OLDEST.comparator()).map { it.id })
    }

    private fun document(id: String, title: String, createdAt: Long, size: Long) = Document(
        id = id,
        contentHash = "hash-$id",
        name = "$id.pdf",
        title = title,
        type = DocType.PDF,
        createdAt = createdAt,
        fileSize = size,
    )
}
