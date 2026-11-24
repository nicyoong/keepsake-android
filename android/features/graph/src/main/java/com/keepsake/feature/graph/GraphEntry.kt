package com.keepsake.feature.graph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Binds the explorer view model to the screen and forwards document openings. */
@Composable
fun GraphEntry(
    onOpenDocument: (String) -> Unit,
    onOpenEvent: (String) -> Unit = {},
    documentId: String? = null,
    entityId: String? = null,
    modifier: Modifier = Modifier,
    viewModel: GraphViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(documentId, entityId) {
        viewModel.load(documentId = documentId, entityId = entityId)
    }
    LaunchedEffect(viewModel, onOpenDocument) {
        viewModel.events.collect { event ->
            when (event) {
                is GraphUiEvent.OpenDocument -> onOpenDocument(event.documentId)
                is GraphUiEvent.OpenEvent -> onOpenEvent(event.eventId)
            }
        }
    }

    GraphScreen(
        state = state,
        actions = GraphActions(
            expand = viewModel::expand,
            collapse = viewModel::collapse,
            reset = viewModel::reset,
            selectNode = viewModel::selectNode,
            selectEdge = viewModel::selectEdge,
            dismissSelection = viewModel::dismissSelection,
            toggleList = viewModel::toggleList,
            toggleNodeType = viewModel::toggleNodeType,
            toggleRelationshipType = viewModel::toggleRelationshipType,
            clearFilters = viewModel::clearFilters,
            openDocument = viewModel::openDocument,
            openEvent = viewModel::openEvent,
            openEntity = viewModel::openEntity,
            confirmEdge = viewModel::confirmEdge,
            rejectEdge = viewModel::rejectEdge,
            deleteEdge = viewModel::deleteEdge,
            createRelationship = viewModel::createRelationship,
            merge = viewModel::merge,
            undoMerge = viewModel::undoMerge,
            consumeMessage = viewModel::consumeMessage,
        ),
        modifier = modifier,
    )
}
