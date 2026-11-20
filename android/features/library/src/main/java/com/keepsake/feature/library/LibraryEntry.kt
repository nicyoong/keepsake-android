package com.keepsake.feature.library

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.feature.ingest.importer.ImportSheet
import com.keepsake.feature.ingest.importer.ImportSourceDialog
import com.keepsake.feature.ingest.importer.ImportViewModel

/** Binds the library view model to the screen and reports one shot outcomes. */
@Composable
fun LibraryEntry(
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier,
    openImport: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    viewModel: LibraryViewModel = hiltViewModel(),
    importViewModel: ImportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val importState by importViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSources by rememberSaveable { mutableStateOf(false) }
    var requestedImport by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        importViewModel.startImport(uris.map(Uri::toString))
    }
    val pick: (Array<String>) -> Unit = { mimeTypes ->
        showSources = false
        picker.launch(mimeTypes)
    }

    LaunchedEffect(Unit) { importViewModel.importShared() }

    LaunchedEffect(openImport) {
        if (openImport && !requestedImport) {
            requestedImport = true
            showSources = true
        }
    }
    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.events.collect { event -> snackbarHostState.showSnackbar(event.message()) }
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
        onImport = { showSources = true },
        modifier = modifier,
    )

    if (showSources) {
        ImportSourceDialog(
            onPickPdf = { pick(arrayOf("application/pdf")) },
            onPickImages = { pick(arrayOf("image/png", "image/jpeg")) },
            onDismiss = { showSources = false },
        )
    }
    ImportSheet(
        state = importState,
        onCancel = importViewModel::cancel,
        onDismiss = importViewModel::dismiss,
    )
}

/** The short text shown after a library action completes. */
internal fun LibraryUiEvent.message(): String = when (this) {
    is LibraryUiEvent.Deleted -> "Deleted $count"
    is LibraryUiEvent.DeleteFailed -> "Could not delete $count"
}
