package com.keepsake.domain.search

/** A validated search call: a parsed query, filters and a bounded page size. */
data class SearchRequest(
    val query: ParsedSearchQuery.Valid,
    val filter: SearchFilter = SearchFilter(),
    val limit: Int = DEFAULT_LIMIT,
    val cursor: SearchCursor? = null,
) {
    init {
        require(limit in 1..MAX_LIMIT) { "limit must be between 1 and $MAX_LIMIT" }
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_LIMIT = 50
    }
}
