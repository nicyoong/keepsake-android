package com.keepsake.feature.library

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Binds the library view model to the screen and reports one shot outcomes. */
@Composable
fun LibraryEntry(
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event.message())
        }
    }

    LibraryScreen(
        state = state,
        onOpenDocument = onOpenDocument,
        onToggleSelection = viewModel::toggleSelection,
        onSearchChange = viewModel::setSearch,
        onTypeChange = viewModel::setType,
        onStatusChange = viewModel::setStatus,
        onDateChange = viewModel::setDateRange,
        onSortChange = viewModel::setSort,
        onViewModeChange = viewModel::setViewMode,
        onClearFilters = viewModel::clearFilters,
        onClearSelection = viewModel::clearSelection,
        onDeleteSelected = viewModel::deleteSelected,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

/** The short text shown after a library action completes. */
internal fun LibraryUiEvent.message(): String = when (this) {
    is LibraryUiEvent.Deleted -> "Deleted $count"
    is LibraryUiEvent.DeleteFailed -> "Could not delete $count"
}
