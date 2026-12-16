package com.keepsake.domain.intelligence

import kotlinx.coroutines.flow.first

/**
 * Loads two analyzed documents and stores the findings between them. A document with no
 * stored result is skipped, and nothing is stored when both ids are the same. A new
 * comparison replaces the old findings of the pair, even when it finds nothing.
 */
class ReconcileDocumentPair(
    private val intelligence: IntelligenceRepository,
    private val repository: ReconciliationRepository,
    private val reconcile: ReconcileDocuments = ReconcileDocuments(),
) {
    suspend operator fun invoke(firstDocumentId: String, secondDocumentId: String): Int {
        if (firstDocumentId == secondDocumentId) return 0
        val leftId = minOf(firstDocumentId, secondDocumentId)
        val rightId = maxOf(firstDocumentId, secondDocumentId)
        val left = intelligence.observe(leftId).first() ?: return 0
        val right = intelligence.observe(rightId).first() ?: return 0
        return repository.replacePair(leftId, rightId, reconcile(left, right))
    }
}
