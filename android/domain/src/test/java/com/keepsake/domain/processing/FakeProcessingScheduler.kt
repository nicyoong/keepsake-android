package com.keepsake.domain.processing

/** Records every document the engine asked to process. */
internal class FakeProcessingScheduler : ProcessingScheduler {
    val scheduled = mutableListOf<String>()

    override fun schedule(documentId: String) {
        scheduled += documentId
    }
}
