package com.keepsake.domain.intelligence

import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.processing.ExtractionRepository
import kotlinx.coroutines.CancellationException

/**
 * Runs one intelligence pass over the stored chunks and publishes it under the next
 * extraction version. A failure is recorded without replacing the current result.
 */
class AnalyzeDocument(
    private val documents: DocumentRepository,
    private val extractions: ExtractionRepository,
    private val repository: IntelligenceRepository,
    private val analyzer: DocumentAnalyzer = DocumentAnalyzer(),
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val failures = AnalysisFailures(repository, now)

    suspend operator fun invoke(documentId: String): Boolean {
        val version = repository.latestVersion(documentId) + 1
        val chunks = extractions.chunks(documentId)
        if (chunks.isEmpty()) return failures.noText(documentId, version)
        return try {
            val fileName = documents.byId(documentId)?.name.orEmpty()
            repository.publish(
                analyzer.analyze(documentId, chunks, fileName, extractionVersion = version),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failures.exception(documentId, version, e)
            false
        }
    }
}
