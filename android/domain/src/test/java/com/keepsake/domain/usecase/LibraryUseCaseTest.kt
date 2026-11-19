package com.keepsake.domain.usecase

import com.keepsake.core.common.Result
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.library.LibraryQuery
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryUseCaseTest {

    private val documents = FakeDocumentRepository().apply {
        seed(
            document("a", createdAt = 1L),
            document("b", createdAt = 2L),
            document("c", createdAt = 3L),
        )
    }

    @Test
    fun `page and count use cases read through the repository`() = runTest {
        val page = ObserveLibraryPage(documents)(LibraryQuery(), limit = 500, offset = -4).first()
        val count = ObserveLibraryCount(documents)(LibraryQuery()).first()

        assertEquals(listOf("c", "b", "a"), page.map { it.id })
        assertEquals(3, count)
    }

    @Test
    fun `bulk delete reports affected rows and rejects an empty selection`() = runTest {
        val delete = DeleteDocuments(documents)

        val deleted = delete(listOf("a", "b", "missing"), at = 9_000L)
        assertEquals(2, deleted.getOrNull())
        assertEquals(1, ObserveLibraryCount(documents)(LibraryQuery()).first())

        val empty = delete(emptyList(), at = 9_100L)
        assertTrue(empty is Result.Failure)
        assertEquals(1, ObserveLibraryCount(documents)(LibraryQuery()).first())
    }

    private fun document(id: String, createdAt: Long) = Document(
        id = id,
        contentHash = "hash-$id",
        name = "$id.pdf",
        title = id.uppercase(),
        type = DocType.PDF,
        createdAt = createdAt,
    )
}
