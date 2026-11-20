package com.keepsake.feature.ingest.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.domain.ingest.DocumentImporter
import com.keepsake.domain.ingest.ImportableFile
import com.keepsake.domain.ingest.IngestionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Resolves a picker URI into a readable source without exposing Android types. */
interface ImportSources {
    fun file(uri: String): ImportableFile?
}

/** Runs one import at a time and reports progress for every selected file. */
@HiltViewModel
class ImportViewModel @Inject constructor(
    private val importer: DocumentImporter,
    private val sources: ImportSources,
    private val sharedImports: SharedImportQueue,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()
    private var running: Job? = null

    fun startImport(uris: List<String>) {
        if (uris.isEmpty() || _uiState.value.isRunning) return
        val items = uris.map { ImportItem(id = it, name = sources.file(it)?.displayName ?: FALLBACK_NAME) }
        _uiState.update { it.copy(items = it.items + items, isRunning = true) }
        running = viewModelScope.launch {
            try {
                items.forEach { item -> importOne(item) }
            } catch (e: CancellationException) {
                markPendingCancelled()
                throw e
            } finally {
                _uiState.update { it.copy(isRunning = false) }
            }
        }
    }

    /** Imports content another application shared with Keepsake. */
    fun importShared() {
        startImport(sharedImports.take())
    }

    fun cancel() {
        running?.cancel()
        markPendingCancelled()
    }

    fun dismiss() {
        if (!_uiState.value.isRunning) _uiState.value = ImportUiState()
    }

    private suspend fun importOne(item: ImportItem) {
        val file = sources.file(item.id)
        if (file == null) {
            update(item.id, ImportStatus.FAILED, "The file could not be read")
            return
        }
        update(item.id, ImportStatus.RUNNING)
        when (val result = importer.import(file) { progress ->
            _uiState.update { it.withProgress(item.id, progress) }
        }) {
            is IngestionResult.Imported -> update(item.id, ImportStatus.IMPORTED)
            is IngestionResult.Duplicate ->
                update(item.id, ImportStatus.DUPLICATE, "Already in your library: ${result.title}")
            is IngestionResult.Rejected ->
                update(item.id, ImportStatus.FAILED, result.error.message())
        }
    }

    private fun update(id: String, status: ImportStatus, message: String? = null) {
        _uiState.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(status = status, message = message) else it })
        }
    }

    private fun markPendingCancelled() {
        _uiState.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.isPending) it.copy(status = ImportStatus.CANCELLED, message = "The import was cancelled") else it
                },
                isRunning = false,
            )
        }
    }

    private companion object {
        const val FALLBACK_NAME = "Document"
    }
}
