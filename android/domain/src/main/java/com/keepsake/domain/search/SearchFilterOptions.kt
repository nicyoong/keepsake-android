package com.keepsake.domain.search

/** A selectable filter value with a stable id and a display label. */
data class SearchOption(val id: String, val label: String)

/** The tags and recognized entities a filter sheet can offer. */
data class SearchFilterOptions(
    val tags: List<SearchOption> = emptyList(),
    val people: List<SearchOption> = emptyList(),
    val organizations: List<SearchOption> = emptyList(),
)
