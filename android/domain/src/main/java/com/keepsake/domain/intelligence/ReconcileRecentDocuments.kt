package com.keepsake.domain.intelligence

import com.keepsake.domain.DocumentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Reconciles one analyzed document with the most recent documents. A failing pair is
 * skipped, so a cross document problem never fails the processing job.
 */
class ReconcileRecentDocuments(
    private val documents: DocumentRepository,
    private val pair: ReconcileDocumentPair,
    private val limit: Int = 5,
) {
    suspend operator fun invoke(documentId: String): Int {
        val others = documents.observeRecent(limit + 1).first()
            .map { it.id }
            .filter { it != documentId }
            .take(limit)
        return others.sumOf { other ->
            try {
                pair(documentId, other)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                0
            }
        }
    }
}
