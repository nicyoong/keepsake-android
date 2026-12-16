package com.keepsake.domain.intelligence

import kotlinx.coroutines.flow.Flow

/** Stores and reads cross document findings. Recording never replaces a field. */
interface ReconciliationRepository {
    /** Replaces every finding between the two documents with [findings]. */
    suspend fun replacePair(
        firstDocumentId: String,
        secondDocumentId: String,
        findings: List<ReconciliationFinding>,
    ): Int

    /** Emits the stored findings for one document again after each change. */
    fun observeForDocument(documentId: String): Flow<List<ReconciliationFinding>>
}
