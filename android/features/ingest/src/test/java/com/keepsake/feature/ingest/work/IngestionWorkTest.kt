package com.keepsake.feature.ingest.work

import org.junit.Assert.assertEquals
import org.junit.Test

class IngestionWorkTest {

    @Test
    fun `each document gets one unique work name`() {
        assertEquals("validate-d1", IngestionWork.uniqueName("d1"))
        assertEquals("validate-d2", IngestionWork.uniqueName("d2"))
        assertEquals("documentId", IngestionWork.KEY_DOCUMENT_ID)
        assertEquals(3, IngestionWork.MAX_ATTEMPTS)
    }

    @Test
    fun `a valid document succeeds on the first attempt`() {
        assertEquals(IngestionAttempt.SUCCEEDED, nextAttempt(valid = true, attempt = 0))
        assertEquals(IngestionAttempt.SUCCEEDED, nextAttempt(valid = true, attempt = 2))
    }

    @Test
    fun `an invalid document retries with backoff until the limit`() {
        assertEquals(IngestionAttempt.RETRY, nextAttempt(valid = false, attempt = 0))
        assertEquals(IngestionAttempt.RETRY, nextAttempt(valid = false, attempt = 1))
        assertEquals(IngestionAttempt.FAILED, nextAttempt(valid = false, attempt = 2))
        assertEquals(IngestionAttempt.FAILED, nextAttempt(valid = false, attempt = 9))
    }
}
