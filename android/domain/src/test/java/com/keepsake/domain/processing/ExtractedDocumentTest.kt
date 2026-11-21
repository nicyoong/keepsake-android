package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractedDocumentTest {

    private val pages = listOf(
        PageText(1, "Lease agreement", TextSource.EMBEDDED),
        PageText(2, "", TextSource.OCR, confidence = 0.4f),
        PageText(3, "Signature page", TextSource.OCR, confidence = 0.9f),
    )

    @Test
    fun `pages keep their numbers and text`() {
        val document = ExtractedDocument(pages)
        assertEquals(3, document.pages.size)
        assertEquals("Signature page", document.page(3)?.text)
        assertEquals(TextSource.OCR, document.page(3)?.source)
        assertEquals(0.9f, document.page(3)?.confidence)
        assertNull(document.page(4))
    }

    @Test
    fun `ocr pages list only pages that produced text`() {
        val document = ExtractedDocument(pages)
        assertEquals(listOf(3), document.ocrPages)
        assertEquals(29, document.characterCount)
        assertFalse(document.isEmpty)
    }

    @Test
    fun `a document without text is empty`() {
        assertTrue(ExtractedDocument.Empty.isEmpty)
        assertTrue(ExtractedDocument(listOf(PageText(1, "  ", TextSource.EMBEDDED))).isEmpty)
        assertEquals(emptyList<Int>(), ExtractedDocument.Empty.ocrPages)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `pages must be numbered from one without gaps`() {
        ExtractedDocument(listOf(PageText(2, "second", TextSource.EMBEDDED)))
    }
}
