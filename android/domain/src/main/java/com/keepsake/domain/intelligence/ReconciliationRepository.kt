package com.keepsake.domain.intelligence

/** Stores cross document findings. Recording a finding never replaces a field. */
interface ReconciliationRepository {
    suspend fun record(findings: List<ReconciliationFinding>): Int
    suspend fun forDocument(documentId: String): List<ReconciliationFinding>
}
