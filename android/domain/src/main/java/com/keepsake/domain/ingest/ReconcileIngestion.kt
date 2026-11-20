package com.keepsake.domain.ingest

import com.keepsake.domain.DocumentRepository

/**
 * Startup recovery: stale staging copies from an interrupted process are removed and
 * documents still queued from an earlier run get their validation scheduled again.
 */
class ReconcileIngestion(
    private val storage: DocumentFileStorage,
    private val documents: DocumentRepository,
    private val scheduler: IngestionScheduler,
    private val staleAfterMillis: Long = STALE_AFTER_MILLIS,
) {
    suspend operator fun invoke(): Int {
        val removed = storage.cleanStaging(staleAfterMillis)
        documents.pendingIngest().forEach { scheduler.schedule(it.id) }
        return removed
    }

    companion object {
        const val STALE_AFTER_MILLIS = 24L * 60 * 60 * 1000
    }
}
