package com.keepsake.domain.usecase

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.FakeDocumentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}
