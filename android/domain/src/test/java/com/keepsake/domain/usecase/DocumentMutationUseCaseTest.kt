package com.keepsake.domain.usecase

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.FakeDocumentRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentMutationUseCaseTest {

    private val repository = FakeDocumentRepository()

    private val document = Document(
        id = "d1",
        contentHash = "hash-d1",
        name = "lease.pdf",
        type = DocType.PDF,
        createdAt = 1_000L,
    )

    @Test
    fun `saving metadata trims the title and stores the summary`() = runTest {
        repository.seed(document)

        assertTrue(SaveDocumentMetadata(repository)("d1", "  Lease  ", "Signed", 2_000L).isSuccess)

        val saved = repository.byId("d1")!!
        assertEquals("Lease", saved.title)
        assertEquals("Signed", saved.summary)
        assertEquals(2_000L, saved.updatedAt)
    }

    @Test
    fun `saving metadata rejects a blank title`() = runTest {
        repository.seed(document)

        val result = SaveDocumentMetadata(repository)("d1", "   ", null, 2_000L)

        assertFalse(result.isSuccess)
        assertEquals("lease.pdf", repository.byId("d1")!!.title)
    }

    @Test
    fun `deleting a document writes a tombstone`() = runTest {
        repository.seed(document)

        assertTrue(DeleteDocument(repository)("d1", 3_000L).isSuccess)
        assertNotNull(repository.byId("d1")!!.deletedAt)
    }

    @Test
    fun `mutations fail for unknown documents`() = runTest {
        assertFalse(DeleteDocument(repository)("missing", 3_000L).isSuccess)
        assertFalse(SaveDocumentMetadata(repository)("missing", "Title", null, 3_000L).isSuccess)
    }
}
