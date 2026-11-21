package com.keepsake.domain.processing

/** Asks for background extraction of one stored document. */
fun interface ProcessingScheduler {
    fun schedule(documentId: String)
}
