package com.keepsake.domain.ingest

/** Enqueues the post import validation for one stored document. */
fun interface IngestionScheduler {
    fun schedule(documentId: String)
}
