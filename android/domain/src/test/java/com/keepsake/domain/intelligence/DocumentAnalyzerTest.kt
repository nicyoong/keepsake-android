package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentAnalyzerTest {

    private val invoice = """
        INVOICE
        Invoice No: INV-42
        Issuer: Northwind Supply Sdn Bhd
        Bill To: Example Design Studio
        Issue Date: 2026-01-12
        Due Date: 2026-02-11
        Subtotal: RM 1,000.00
        Tax: RM 100.00
        Total: RM 1,100.00
    """.trimIndent()

    private fun analyze(text: String) = DocumentAnalyzer(now = { 5_000L }).analyze(
        "d1",
        listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        "invoice.pdf",
    )

    @Test
    fun `an invoice is classified and its fields carry evidence`() {
        val result = analyze(invoice)
        assertEquals(DocumentCategory.INVOICE, result.category)
        assertEquals(Confidence.HIGH, result.categoryConfidence)
        assertEquals("1100.00", result.fields.single { it.name == FieldNames.TOTAL }.value)
        assertTrue(result.fields.all { it.evidence != null })
        assertEquals(5_000L, result.updatedAt)
    }

    @Test
    fun `an ambiguous classification asks for review`() {
        val result = analyze("INVOICE RECEIPT")
        assertEquals(Confidence.LOW, result.categoryConfidence)
        assertTrue(result.needsReview)
        assertTrue(result.issues.any { it.code == "classification_needs_review" })
    }
}
