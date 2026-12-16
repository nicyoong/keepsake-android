package com.keepsake.feature.library.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Binds the document detail view model to the screen and leaves after deletion. */
@Composable
fun DocumentDetailEntry(
    onBack: () -> Unit,
    onRelationships: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DocumentDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, onBack) {
        viewModel.events.collect { onBack() }
    }

    DocumentDetailScreen(
        state = state,
        onBack = onBack,
        onDelete = viewModel::delete,
        onRetry = viewModel::retry,
        onAnalyze = viewModel::analyze,
        onReview = viewModel::review,
        onCorrectCategory = viewModel::correctCategory,
        onRelationships = onRelationships,
        modifier = modifier,
    )
}
