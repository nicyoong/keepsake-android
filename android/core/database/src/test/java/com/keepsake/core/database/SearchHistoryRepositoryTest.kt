package com.keepsake.core.database

import com.keepsake.domain.search.SearchHistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SearchHistoryRepositoryTest {
    private val db = searchDatabase()
    private val repository = RoomSearchHistoryRepository(db, db.searchHistoryDao())

    @After
    fun tearDown() = db.close()

    @Test
    fun `a recorded query is persisted and read newest first`() = runTest {
        repository.record("acme invoice", 1_000L)
        repository.record("lease", 2_000L)

        assertEquals(listOf("lease", "acme invoice"), repository.observeRecent().first().map { it.query })
    }

    @Test
    fun `a repeated query replaces its earlier entry`() = runTest {
        repository.record("acme", 1_000L)
        repository.record("lease", 2_000L)
        repository.record("  ACME  ", 3_000L)

        val recent = repository.observeRecent().first()
        assertEquals(2, recent.size)
        assertEquals("ACME", recent.first().query)
    }

    @Test
    fun `a blank query is not recorded`() = runTest {
        assertEquals(false, repository.record("   ", 1_000L))
        assertTrue(repository.observeRecent().first().isEmpty())
    }

    @Test
    fun `an entry can be deleted and the whole history cleared`() = runTest {
        repository.record("acme", 1_000L)
        repository.record("lease", 2_000L)
        val newest = repository.observeRecent().first().first()

        assertTrue(repository.delete(newest.id))
        assertEquals(listOf("acme"), repository.observeRecent().first().map { it.query })

        repository.clear()
        assertTrue(repository.observeRecent().first().isEmpty())
    }

    @Test
    fun `history keeps only the configured limit`() = runTest {
        repeat(SearchHistoryRepository.LIMIT + 5) { index ->
            repository.record("query $index", index.toLong())
        }

        val recent = repository.observeRecent().first()
        assertEquals(SearchHistoryRepository.LIMIT, recent.size)
        assertEquals("query ${SearchHistoryRepository.LIMIT + 4}", recent.first().query)
    }
}
