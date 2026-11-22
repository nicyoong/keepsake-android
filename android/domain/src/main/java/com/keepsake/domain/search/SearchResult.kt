package com.keepsake.domain.search

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState

/**
 * One document match. [snippet] comes from the indexed source text, [page] and
 * [chunkId] point back to the exact extracted content, and [score] is the FTS5
 * BM25 value where a lower number is a better match.
 */
data class SearchResult(
    val documentId: String,
    val title: String,
    val fileName: String,
    val type: DocType,
    val state: IngestState,
    val snippet: SearchSnippet,
    val page: Int?,
    val chunkId: String?,
    val category: SearchCategory,
    val score: Double,
    val createdAt: Long,
) {
    val hasPage: Boolean
        get() = page != null

    val hasTextLocation: Boolean
        get() = chunkId != null || page != null
}
