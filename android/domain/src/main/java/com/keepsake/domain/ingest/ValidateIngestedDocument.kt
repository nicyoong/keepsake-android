package com.keepsake.domain.ingest

import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.processing.StartProcessing
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException

class ValidateIngestedDocument(
    private val documents: DocumentRepository,
    private val jobs: ProcessingJobRepository,
    private val storage: DocumentFileStorage,
    private val startProcessing: StartProcessing,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(documentId: String): Boolean {
        val job = jobs.byId(jobId(documentId))
        if (job?.status?.isTerminal == true) return job.status == ProcessingJobStatus.SUCCEEDED
        val document = documents.byId(documentId)
        val valid = document != null && try {
            storage.exists(document.storagePath) &&
                sha256(storage.open(document.storagePath)) == document.contentHash
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        val at = now()
        documents.markState(documentId, if (valid) IngestState.READY else IngestState.FAILED, at)
        job?.let {
            val status = if (valid) ProcessingJobStatus.SUCCEEDED else ProcessingJobStatus.FAILED
            jobs.updateStatus(it.id, status, if (valid) null else "Stored file failed validation", at)
        }
        if (valid) {
            try {
                startProcessing(documentId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The stored copy is valid; startup reconciliation schedules extraction.
            }
        }
        return valid
    }

    private fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        input.use {
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = it.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun jobId(documentId: String) = "$documentId-parse"
    }
}
