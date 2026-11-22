package com.keepsake.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeSearchBar
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchResult

/** The search destination. Every value comes from [SearchUiState]. */
@Composable
fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClearQuery: () -> Unit,
    onOpenResult: (SearchResult) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleType: (DocType) -> Unit,
    onToggleState: (IngestState) -> Unit,
    onToggleCategory: (SearchCategory) -> Unit,
    onDateRangeChange: (LibraryDateRange) -> Unit,
    onTagChange: (String?) -> Unit,
    onPersonChange: (String?) -> Unit,
    onOrganizationChange: (String?) -> Unit,
    onUseHistory: (SearchHistoryEntry) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filtersOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "${state.indexedDocuments} indexed",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        KeepsakeSearchBar(
            query = state.query,
            onQueryChange = onQueryChange,
            placeholder = "Words, phrases, people",
            onSearch = onSubmit,
            onClear = onClearQuery,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KeepsakeFilterChip(
                label = if (state.filter.activeCount > 0) {
                    "Filters (${state.filter.activeCount})"
                } else {
                    "Filters"
                },
                selected = state.isFiltered,
                onClick = { filtersOpen = true },
            )
            if (state.isFiltered) {
                TextButton(onClick = onClearFilters) { Text("Clear filters") }
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                state.isSearching -> KeepsakeLoadingIndicator(Modifier.align(Alignment.Center))
                state.invalidMessage != null -> KeepsakeErrorState(
                    message = state.invalidMessage,
                    title = "Check the search",
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                state.errorMessage != null -> KeepsakeErrorState(
                    message = state.errorMessage,
                    title = "Search did not run",
                    retryLabel = "Try again",
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                state.showHistory -> SearchHistoryList(
                    history = state.history,
                    onUse = onUseHistory,
                    onDelete = onDeleteHistory,
                    onClearAll = onClearHistory,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                state.showInitial -> KeepsakeEmptyState(
                    title = "Search your archive",
                    hint = if (state.indexedDocuments == 0) {
                        "Documents become searchable after their text is extracted."
                    } else {
                        "Find a phrase, a person, an invoice number or a date."
                    },
                    icon = KeepsakeIcons.Search,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                state.showNoResults -> KeepsakeEmptyState(
                    title = "No matches",
                    hint = "Try a shorter phrase or remove a filter.",
                    icon = KeepsakeIcons.Search,
                    actionLabel = if (state.isFiltered) "Clear filters" else null,
                    onAction = onClearFilters.takeIf { state.isFiltered },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.ListGap),
                ) {
                    items(state.results, key = { it.documentId }) { result ->
                        SearchResultCard(result = result, onClick = { onOpenResult(result) })
                    }
                    if (state.canLoadMore) {
                        item(key = "more") {
                            TextButton(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isLoadingMore,
                            ) {
                                Text(if (state.isLoadingMore) "Searching" else "Load more")
                            }
                        }
                    }
                }
            }
        }
    }

    if (filtersOpen) {
        SearchFilterDialog(
            filter = state.filter,
            dateRange = state.dateRange,
            options = state.options,
            onToggleType = onToggleType,
            onToggleState = onToggleState,
            onToggleCategory = onToggleCategory,
            onDateRangeChange = onDateRangeChange,
            onTagChange = onTagChange,
            onPersonChange = onPersonChange,
            onOrganizationChange = onOrganizationChange,
            onClearAll = onClearFilters,
            onDismiss = { filtersOpen = false },
        )
    }
}
