package com.keepsake.domain.search

/**
 * A keyset position in the ranked result stream. [score] is the BM25 value and
 * [rowId] is the stable tie breaker, so the next page cannot repeat or skip a row
 * while the index is unchanged.
 */
data class SearchCursor(val score: Double, val rowId: Long)

/** One page of ranked results plus the cursor for the following page. */
data class SearchPage(
    val results: List<SearchResult>,
    val next: SearchCursor?,
    val hasMore: Boolean,
)
