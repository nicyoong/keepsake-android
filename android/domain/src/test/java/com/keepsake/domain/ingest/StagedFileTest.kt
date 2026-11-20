package com.keepsake.domain.ingest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.IOException

class StagedFileTest {

    @Test
    fun `a staged file carries its identity, size and hash`() {
        val staged = StagedFile("d1", "staging/d1.part", "pdf", 12L, "abc")
        assertEquals("d1", staged.documentId)
        assertEquals("staging/d1.part", staged.stagingPath)
        assertEquals(12L, staged.sizeBytes)
        assertEquals("abc", staged.sha256)
    }

    @Test
    fun `an ingestion exception keeps the reason and the cause`() {
        val cause = IOException("no read")
        val failure = IngestionException(IngestionError.Inaccessible, cause)
        assertSame(IngestionError.Inaccessible, failure.error)
        assertSame(cause, failure.cause)
    }
}
