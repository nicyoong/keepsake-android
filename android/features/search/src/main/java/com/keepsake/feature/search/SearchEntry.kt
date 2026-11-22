package com.keepsake.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Binds the search view model to the screen and forwards document openings. */
@Composable
fun SearchEntry(
    onOpenDocument: (documentId: String, page: Int?, chunkId: String?, highlight: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, onOpenDocument) {
        viewModel.events.collect { event ->
            when (event) {
                is SearchUiEvent.OpenDocument -> onOpenDocument(
                    event.documentId,
                    event.page,
                    event.chunkId,
                    event.highlight,
                )
            }
        }
    }

    SearchScreen(
        state = state,
        onQueryChange = viewModel::setQuery,
        onSubmit = viewModel::submit,
        onClearQuery = viewModel::clearQuery,
        onOpenResult = viewModel::open,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onClearFilters = viewModel::clearFilters,
        onToggleType = viewModel::toggleType,
        onToggleState = viewModel::toggleState,
        onToggleCategory = viewModel::toggleCategory,
        onDateRangeChange = viewModel::setDateRange,
        onTagChange = viewModel::setTag,
        onPersonChange = viewModel::setPerson,
        onOrganizationChange = viewModel::setOrganization,
        onUseHistory = viewModel::useHistory,
        onDeleteHistory = viewModel::deleteHistory,
        onClearHistory = viewModel::clearHistory,
        modifier = modifier,
    )
}
