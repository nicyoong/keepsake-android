package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.FakeProcessingJobRepository
import com.keepsake.domain.processing.FakeProcessingScheduler
import com.keepsake.domain.processing.StartProcessing
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateIngestedDocumentTest {
    private val documents = FakeDocumentRepository()
    private val jobs = FakeProcessingJobRepository()
    private val storage = FakeDocumentFileStorage()
    private val scheduler = FakeProcessingScheduler()
    private val validate = ValidateIngestedDocument(
        documents, jobs, storage,
        StartProcessing(jobs, scheduler, now = { 9_000L }),
        now = { 9_000L },
    )
    private val bytes = "%PDF-1.7\nbody".toByteArray()
    private val hash = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun `a matching copy becomes ready and its job succeeds`() = runTest {
        documents.seed(
            Document(
                id = "d1", contentHash = hash, name = "grant.pdf", type = DocType.PDF,
                createdAt = 1L, storagePath = "documents/d1/original.pdf",
            ),
        )
        jobs.seed(
            ProcessingJob(
                id = "d1-parse", documentId = "d1", type = ProcessingJobType.PARSE,
                status = ProcessingJobStatus.QUEUED,
            ),
        )
        storage.promoted["documents/d1/original.pdf"] = bytes

        assertTrue(validate("d1"))

        assertEquals(IngestState.READY, documents.byId("d1")?.state)
        assertEquals(ProcessingJobStatus.SUCCEEDED, jobs.byId("d1-parse")?.status)
        assertEquals(9_000L, documents.byId("d1")?.updatedAt)
        assertEquals(listOf("d1"), scheduler.scheduled)
    }

    @Test
    fun `a missing or changed copy fails the document and its job`() = runTest {
        documents.seed(
            Document(
                id = "d1", contentHash = hash, name = "grant.pdf", type = DocType.PDF,
                createdAt = 1L, storagePath = "documents/d1/original.pdf",
            ),
        )
        jobs.seed(
            ProcessingJob(
                id = "d1-parse", documentId = "d1", type = ProcessingJobType.PARSE,
                status = ProcessingJobStatus.QUEUED,
            ),
        )

        assertFalse(validate("d1"))
        assertEquals(IngestState.FAILED, documents.byId("d1")?.state)
        assertEquals(ProcessingJobStatus.FAILED, jobs.byId("d1-parse")?.status)
        assertEquals("Stored file failed validation", jobs.byId("d1-parse")?.lastError)

        storage.promoted["documents/d1/original.pdf"] = "other".toByteArray()
        assertFalse(validate("d1"))
    }

    @Test
    fun `a finished job is not validated again`() = runTest {
        documents.seed(
            Document(
                id = "d1", contentHash = hash, name = "grant.pdf", type = DocType.PDF,
                createdAt = 1L, storagePath = "documents/d1/original.pdf",
            ),
        )
        jobs.seed(
            ProcessingJob(
                id = "d1-parse", documentId = "d1", type = ProcessingJobType.PARSE,
                status = ProcessingJobStatus.SUCCEEDED,
            ),
        )

        assertTrue(validate("d1"))
        assertEquals(IngestState.QUEUED, documents.byId("d1")?.state)
    }
}
