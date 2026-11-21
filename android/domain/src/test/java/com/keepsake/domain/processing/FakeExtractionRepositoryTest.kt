package com.keepsake.domain.processing

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeExtractionRepositoryTest {
    private val repository = FakeExtractionRepository()

    @Test
    fun `replacement stores the pages and counts the call`() = runTest {
        assertTrue(
            repository.replaceAll(
                "d1",
                listOf(PageText(1, "one", TextSource.EMBEDDED)),
                emptyList(),
                5L,
            ),
        )

        assertEquals("one", repository.pages("d1").single().text)
        assertEquals(1, repository.replaceCalls)
    }

    @Test
    fun `a configured failure is raised and stores nothing`() = runTest {
        repository.failReplace = true

        val result = runCatching { repository.replaceAll("d1", emptyList(), emptyList(), 5L) }

        assertTrue(result.isFailure)
        assertTrue(repository.pages("d1").isEmpty())
    }
}
