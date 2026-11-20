package com.keepsake.domain.ingest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceInspectorTest {

    @Test
    fun `a pdf source is detected from its first bytes`() {
        val file = TestFile("scan.pdf", PDF_BYTES)

        val detected = SourceInspector.inspect(file)

        assertEquals("pdf", detected.extension)
        assertEquals(1, file.opened)
    }

    @Test
    fun `an unreadable source is reported as inaccessible`() {
        val failure = runCatching {
            SourceInspector.inspect(TestFile("grant.pdf", PDF_BYTES, readable = false))
        }.exceptionOrNull() as IngestionException
        assertSame(IngestionError.Inaccessible, failure.error)
    }

    @Test
    fun `an unsupported source is rejected before it is copied`() {
        val failure = runCatching {
            SourceInspector.inspect(TestFile("notes.txt", "hello".toByteArray(), "text/plain"))
        }.exceptionOrNull() as IngestionException
        assertTrue(failure.error is IngestionError.UnsupportedFormat)
    }
}
