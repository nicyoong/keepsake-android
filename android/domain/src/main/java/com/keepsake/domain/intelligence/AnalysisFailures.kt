package com.keepsake.domain.intelligence

/** Records a failed run with a stable error code, never with extracted document text. */
internal class AnalysisFailures(
    private val repository: IntelligenceRepository,
    private val now: () -> Long,
) {
    suspend fun noText(documentId: String, version: Int): Boolean = repository.recordFailure(
        documentId,
        version,
        DocumentAnalyzer.EXTRACTOR_VERSION,
        "NO_TEXT",
        now(),
    )

    suspend fun exception(documentId: String, version: Int, error: Exception): Boolean =
        repository.recordFailure(
            documentId,
            version,
            DocumentAnalyzer.EXTRACTOR_VERSION,
            error::class.java.simpleName,
            now(),
        )
}
