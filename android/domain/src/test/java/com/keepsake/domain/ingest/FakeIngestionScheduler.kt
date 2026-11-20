package com.keepsake.domain.ingest

/** Records scheduled documents so tests can assert the next stage was requested. */
internal class FakeIngestionScheduler : IngestionScheduler {
    val scheduled = mutableListOf<String>()

    override fun schedule(documentId: String) {
        scheduled += documentId
    }
}
