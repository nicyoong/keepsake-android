package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingErrorTest {

    @Test
    fun `source problems are terminal`() {
        assertFalse(ProcessingError.MissingSource().recoverable)
        assertFalse(ProcessingError.CorruptDocument("bad xref").recoverable)
        assertFalse(ProcessingError.EncryptedDocument().recoverable)
        assertFalse(ProcessingError.UnsupportedFormat("docx").recoverable)
    }

    @Test
    fun `infrastructure problems are retried`() {
        assertTrue(ProcessingError.StorageFailure("disk").recoverable)
        assertTrue(ProcessingError.DatabaseFailure("locked").recoverable)
        assertTrue(ProcessingError.OcrUnavailable("model missing").recoverable)
        assertTrue(ProcessingError.OcrFailed().recoverable)
    }

    @Test
    fun `every error reports a stable category and detail`() {
        val errors = listOf(
            ProcessingError.MissingSource(),
            ProcessingError.UnsupportedFormat(),
            ProcessingError.CorruptDocument("bad"),
            ProcessingError.EncryptedDocument("secret"),
            ProcessingError.OcrUnavailable(),
            ProcessingError.OcrFailed("low"),
            ProcessingError.StorageFailure("io"),
            ProcessingError.DatabaseFailure("db"),
            ProcessingError.Cancelled,
            ProcessingError.Unknown("other"),
        )
        assertEquals(errors.size, errors.map { it.category }.distinct().size)
        assertEquals("bad", ProcessingError.CorruptDocument("bad").detail)
        assertEquals(ProcessingErrorCategory.CANCELLED, ProcessingError.Cancelled.category)
    }

    @Test
    fun `an exception carries the error it was raised for`() {
        val error = ProcessingError.CorruptDocument("bad xref")
        val exception = DocumentProcessingException(error)
        assertEquals(error, exception.error)
        assertEquals("bad xref", exception.message)
    }
}
