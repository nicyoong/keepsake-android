package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileSignatureTest {

    @Test
    fun `a pdf header is recognized`() {
        val detected = FileSignature.detect("%PDF-1.7 content".toByteArray())
        assertEquals(DocType.PDF, detected?.type)
        assertEquals("application/pdf", detected?.mimeType)
        assertEquals("pdf", detected?.extension)
    }

    @Test
    fun `png and jpeg headers are recognized with their own extensions`() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0)
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals("png", FileSignature.detect(png)?.extension)
        assertEquals("jpg", FileSignature.detect(jpeg)?.extension)
    }

    @Test
    fun `an unrecognized or truncated header is not a supported format`() {
        assertNull(FileSignature.detect(byteArrayOf()))
        assertNull(FileSignature.detect("%PD".toByteArray()))
        assertNull(FileSignature.detect("plain text".toByteArray()))
    }
}
