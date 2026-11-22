package com.keepsake.feature.search

import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.search.SearchFilter
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchResult

/**
 * Everything the search screen renders. The screen never holds search logic:
 * results, history, filters and messages all arrive from the view model.
 */
data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter(),
    val dateRange: LibraryDateRange = LibraryDateRange.ANY,
    val results: List<SearchResult> = emptyList(),
    val history: List<SearchHistoryEntry> = emptyList(),
    val options: SearchFilterOptions = SearchFilterOptions(),
    val hasSearched: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val invalidMessage: String? = null,
    val errorMessage: String? = null,
    val indexedDocuments: Int = 0,
) {
    val showHistory: Boolean
        get() = query.isBlank() && history.isNotEmpty() && !isSearching

    val showInitial: Boolean
        get() = query.isBlank() && !isSearching && invalidMessage == null

    val showNoResults: Boolean
        get() = hasSearched && results.isEmpty() && !isSearching &&
            invalidMessage == null && errorMessage == null

    val isFiltered: Boolean
        get() = filter.isActive
}
