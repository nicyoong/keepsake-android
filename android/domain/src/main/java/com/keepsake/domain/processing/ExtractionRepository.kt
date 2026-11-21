package com.keepsake.domain.processing

import com.keepsake.core.model.Chunk
import kotlinx.coroutines.flow.Flow

/**
 * Reads the extraction output of one document. Pages and chunks are ordered by page and
 * chunk index, so the detail screen can render them without sorting.
 */
interface ExtractionRepository {
    fun observePages(documentId: String): Flow<List<PageText>>
    fun observeChunks(documentId: String): Flow<List<Chunk>>
    suspend fun pages(documentId: String): List<PageText>
    suspend fun chunks(documentId: String): List<Chunk>

    /** Replaces every page and chunk of one document inside one transaction. */
    suspend fun replaceAll(
        documentId: String,
        pages: List<PageText>,
        chunks: List<Chunk>,
        at: Long,
    ): Boolean
}
