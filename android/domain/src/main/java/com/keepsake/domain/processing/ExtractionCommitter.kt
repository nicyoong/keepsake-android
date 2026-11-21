package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob

/**
 * Stores the result of one successful extraction. Pages and chunks are replaced together,
 * so a repeated run leaves one copy of the output rather than two.
 */
class ExtractionCommitter(
    private val extractions: ExtractionRepository,
    private val recorder: ProcessingStateRecorder,
    private val planner: ChunkPlanner = ChunkPlanner(),
    private val maxChunks: Int = ProcessingLimits.MAX_CHUNKS,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun commit(
        job: ProcessingJob,
        documentId: String,
        extracted: ExtractedDocument,
        durationMillis: Long,
    ): ProcessingOutcome {
        val chunks = planner.plan(documentId, extracted, now())
        extractions.replaceAll(documentId, extracted.pages, chunks, now())
        val truncated = extracted.pages.size >= ProcessingLimits.MAX_PAGES ||
            chunks.size >= maxChunks
        val stage = if (extracted.isEmpty || truncated) {
            ProcessingStage.NEEDS_REVIEW
        } else {
            ProcessingStage.COMPLETED
        }
        recorder.completed(job, documentId, stage)
        val result = ProcessingResult(
            pageCount = extracted.pages.size,
            chunkCount = chunks.size,
            ocrPageCount = extracted.ocrPages.size,
            durationMillis = durationMillis,
        )
        return if (stage == ProcessingStage.COMPLETED) {
            ProcessingOutcome.Completed(result)
        } else {
            ProcessingOutcome.NeedsReview(result)
        }
    }
}
