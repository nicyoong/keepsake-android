package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.FakeDocumentRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileIngestionTest {

    @Test
    fun `stale staging is cleaned and only queued documents are rescheduled`() = runTest {
        val documents = FakeDocumentRepository()
        documents.seed(
            document("queued", IngestState.QUEUED),
            document("ready", IngestState.READY),
        )
        val storage = FakeDocumentFileStorage().apply {
            staging["staging/old.part"] = byteArrayOf(1)
        }
        val scheduler = FakeIngestionScheduler()
        val reconcile = ReconcileIngestion(storage, documents, scheduler)

        val removed = reconcile()

        assertEquals(1, removed)
        assertEquals(emptyMap<String, ByteArray>(), storage.staging)
        assertEquals(listOf("queued"), scheduler.scheduled)
    }

    private fun document(id: String, state: IngestState) = Document(
        id = id,
        contentHash = "hash-$id",
        name = "$id.pdf",
        type = DocType.PDF,
        createdAt = 1L,
        state = state,
    )
}
