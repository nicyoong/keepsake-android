package com.keepsake.domain.processing

import kotlinx.coroutines.flow.Flow

/**
 * Reads the extraction output of one document. Pages and chunks are ordered by page and
 * chunk index, so the detail screen can render them without sorting.
 */
interface ExtractionRepository {
    fun observePages(documentId: String): Flow<List<PageText>>
    suspend fun pages(documentId: String): List<PageText>
}
