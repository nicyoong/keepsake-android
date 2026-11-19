package com.keepsake.feature.library

import com.keepsake.core.model.Document
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.library.LibraryQuery

/** Presentation mode for the document library. */
enum class LibraryViewMode { LIST, GRID }

/** Which empty message the screen should show. */
enum class LibraryEmptyReason { NONE, NO_DOCUMENTS, EMPTY_CATEGORY, NO_MATCHES }

/** Immutable state of the library screen. */
data class LibraryUiState(
    val documents: List<Document> = emptyList(),
    val totalCount: Int = 0,
    val query: LibraryQuery = LibraryQuery(),
    val viewMode: LibraryViewMode = LibraryViewMode.LIST,
    val selectedIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) {
    val isSelectionMode: Boolean
        get() = selectedIds.isNotEmpty()

    val hasFilters: Boolean
        get() = query.filter.isActive || query.trimmedSearch.isNotEmpty()

    val canLoadMore: Boolean
        get() = documents.size < totalCount

    val isEmpty: Boolean
        get() = !isLoading && errorMessage == null && documents.isEmpty()

    val emptyReason: LibraryEmptyReason
        get() = when {
            !isEmpty -> LibraryEmptyReason.NONE
            !hasFilters -> LibraryEmptyReason.NO_DOCUMENTS
            query.isCategoryOnly -> LibraryEmptyReason.EMPTY_CATEGORY
            else -> LibraryEmptyReason.NO_MATCHES
        }
}

/** True when only the type filter narrows the library. */
val LibraryQuery.isCategoryOnly: Boolean
    get() = trimmedSearch.isEmpty() && filter.type != null &&
        filter.state == null && filter.tagId == null &&
        filter.dateRange == LibraryDateRange.ANY

/** One-shot messages that the screen shows and then forgets. */
sealed interface LibraryUiEvent {
    data class Deleted(val count: Int) : LibraryUiEvent
    data class DeleteFailed(val count: Int) : LibraryUiEvent
}
