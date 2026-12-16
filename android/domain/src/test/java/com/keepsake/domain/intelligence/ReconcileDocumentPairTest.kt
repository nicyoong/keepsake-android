package com.keepsake.domain.intelligence

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileDocumentPairTest {

    private val intelligence = mockk<IntelligenceRepository>()
    private val repository = mockk<ReconciliationRepository>()

    private fun useCase() = ReconcileDocumentPair(intelligence, repository)

    private fun document(id: String, total: String) = DocumentIntelligence(
        documentId = id,
        category = DocumentCategory.INVOICE,
        categoryConfidence = Confidence.HIGH,
        categoryMethod = ExtractionMethod.RULE,
        fields = listOf(
            ExtractedField(
                id = ExtractedField.idFor(id, FieldNames.TOTAL, 1), documentId = id,
                name = FieldNames.TOTAL, label = "Total", sequence = 1, value = total,
                normalizedValue = total, currency = "EUR", confidence = Confidence.HIGH,
                method = ExtractionMethod.RULE,
            ),
        ),
        extractorVersion = "test",
        extractionVersion = 1,
        updatedAt = 0,
    )

    @Test
    fun `two analyzed documents are reconciled and the findings are recorded`() = runTest {
        coEvery { intelligence.observe("a") } returns flowOf(document("a", "120.00"))
        coEvery { intelligence.observe("b") } returns flowOf(document("b", "130.00"))
        coEvery { repository.record(any()) } returns 1

        assertEquals(1, useCase()("a", "b"))

        coVerify {
            repository.record(
                match { it.single().kind == ReconciliationKind.CONFLICTING_AMOUNT },
            )
        }
    }

    @Test
    fun `the pair order does not change the finding or its id`() = runTest {
        coEvery { intelligence.observe("a") } returns flowOf(document("a", "120.00"))
        coEvery { intelligence.observe("b") } returns flowOf(document("b", "130.00"))
        coEvery { repository.record(any()) } returns 1

        assertEquals(1, useCase()("b", "a"))

        coVerify {
            repository.record(
                match { it.single().left.documentId == "a" && it.single().right.documentId == "b" },
            )
        }
    }

    @Test
    fun `a document without a result records nothing`() = runTest {
        coEvery { intelligence.observe("a") } returns flowOf(document("a", "120.00"))
        coEvery { intelligence.observe("b") } returns flowOf(null)

        assertEquals(0, useCase()("a", "b"))

        coVerify(exactly = 0) { repository.record(any()) }
    }
}
