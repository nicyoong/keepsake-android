package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportRulesTest {
    private val rules = ImportRules(maxFileSizeBytes = 1_000L)
    private val pdf = DetectedFormat(DocType.PDF, "application/pdf", "pdf")
    private val jpeg = DetectedFormat(DocType.IMG, "image/jpeg", "jpg")

    @Test
    fun `a pdf and a jpeg within the limit are accepted`() {
        assertNull(rules.validate("application/pdf", 10L, pdf))
        assertNull(rules.validate("image/jpeg", 10L, jpeg))
        assertNull(rules.validate("image/jpg", 10L, jpeg))
    }

    @Test
    fun `an unknown content type is rejected`() {
        assertTrue(rules.validate("text/plain", 10L, null) is IngestionError.UnsupportedFormat)
        val other = DetectedFormat(DocType.TXT, "text/plain", "txt")
        assertTrue(rules.validate("text/plain", 10L, other) is IngestionError.UnsupportedFormat)
    }

    @Test
    fun `an empty or oversized declared size is rejected`() {
        assertTrue(rules.validate("application/pdf", 0L, pdf) is IngestionError.EmptyFile)
        val tooLarge = rules.validate("application/pdf", 1_001L, pdf)
        assertEquals(1_000L, (tooLarge as IngestionError.FileTooLarge).limitBytes)
        assertNull(rules.validate("application/pdf", 1_000L, pdf))
    }

    @Test
    fun `a declared type that contradicts the bytes is rejected`() {
        assertTrue(rules.validate("image/png", 10L, pdf) is IngestionError.UnsupportedFormat)
        assertNull(rules.validate("application/octet-stream", 10L, pdf))
        assertNull(rules.validate(null, null, pdf))
    }
}
