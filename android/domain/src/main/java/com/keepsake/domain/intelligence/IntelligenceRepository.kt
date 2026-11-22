package com.keepsake.domain.intelligence

import kotlinx.coroutines.flow.Flow

/**
 * Persists intelligence results. Publishing one result is atomic, so a failed reprocess
 * leaves the previous successful result intact.
 */
interface IntelligenceRepository {
    fun observe(documentId: String): Flow<DocumentIntelligence?>
    suspend fun latestVersion(documentId: String): Int

    /** Publishes a fully built result, preserving user reviewed fields and events. */
    suspend fun publish(result: DocumentIntelligence): Boolean

    /** Records a failed extraction run without touching the current published result. */
    suspend fun recordFailure(
        documentId: String,
        version: Int,
        extractorVersion: String,
        error: String,
        at: Long,
    ): Boolean
}
