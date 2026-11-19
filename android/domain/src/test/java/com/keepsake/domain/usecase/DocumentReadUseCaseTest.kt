package com.keepsake.domain.usecase

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.FakeDocumentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentReadUseCaseTest {

    private val repository = FakeDocumentRepository()

    private fun document(id: String, createdAt: Long) = Document(
        id = id,
        contentHash = "hash-$id",
        name = "$id.pdf",
        type = DocType.PDF,
        createdAt = createdAt,
    )

    @Test
    fun `observe documents emits newest first`() = runTest {
        repository.seed(document("old", 1_000L), document("new", 2_000L))

        assertEquals(listOf("new", "old"), ObserveDocuments(repository)().first().map { it.id })
    }

    @Test
    fun `recent documents keep the configured limit`() = runTest {
        repository.seed(document("a", 1L), document("b", 2L), document("c", 3L))

        val recent = ObserveRecentDocuments(repository, limit = 2)().first()

        assertEquals(listOf("c", "b"), recent.map { it.id })
    }

    @Test
    fun `get document by id fails for unknown ids`() = runTest {
        repository.seed(document("known", 1L))

        assertEquals("known", GetDocumentById(repository)("known").getOrNull()?.id)
        assertTrue(GetDocumentById(repository)("missing").isSuccess.not())
    }
}
