package com.keepsake.domain.intelligence

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileRecentDocumentsTest {

    private val documents = mockk<DocumentRepository>()
    private val pair = mockk<ReconcileDocumentPair>()

    private fun useCase(limit: Int = 5) = ReconcileRecentDocuments(documents, pair, limit)

    private fun document(id: String) = Document(id, "h", "$id.pdf", DocType.PDF, 1L)

    @Test
    fun `the new document is compared with the other recent documents`() = runTest {
        val recent = listOf(document("d1"), document("d2"), document("d3"))
        coEvery { documents.observeRecent(6) } returns flowOf(recent)
        coEvery { pair("d1", "d2") } returns 1
        coEvery { pair("d1", "d3") } returns 2

        assertEquals(3, useCase().invoke("d1"))

        coVerify(exactly = 0) { pair("d1", "d1") }
    }

    @Test
    fun `one failing pair does not stop the others`() = runTest {
        coEvery { documents.observeRecent(6) } returns flowOf(listOf(document("d2"), document("d3")))
        coEvery { pair("d1", "d2") } throws IllegalStateException("bad")
        coEvery { pair("d1", "d3") } returns 2

        assertEquals(2, useCase().invoke("d1"))
    }

    @Test
    fun `the comparison count is bounded by the limit`() = runTest {
        val recent = (1..5).map { document("d$it") }
        coEvery { documents.observeRecent(3) } returns flowOf(recent)
        coEvery { pair(any(), any()) } returns 1

        assertEquals(2, useCase(limit = 2).invoke("d1"))

        coVerify(exactly = 2) { pair(any(), any()) }
    }
}
