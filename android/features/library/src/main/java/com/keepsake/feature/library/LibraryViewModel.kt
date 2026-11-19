package com.keepsake.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.model.Document
import com.keepsake.domain.library.LibraryQuery
import com.keepsake.domain.usecase.ObserveLibraryCount
import com.keepsake.domain.usecase.ObserveLibraryPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Owns the library screen. Sorting, filtering and paging are query state, so the
 * database produces each page and the screen never sorts a full collection.
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val pages: ObserveLibraryPage,
    private val counts: ObserveLibraryCount,
) : ViewModel() {

    private data class Request(
        val query: LibraryQuery = LibraryQuery(),
        val visible: Int = PAGE_SIZE,
    )

    private sealed interface Page {
        data object Loading : Page
        data class Ready(val documents: List<Document>) : Page
        data class Failed(val message: String) : Page
    }

    private val request = MutableStateFlow(Request())
    private val viewMode = MutableStateFlow(LibraryViewMode.LIST)
    private val selected = MutableStateFlow<Set<String>>(emptySet())

    private val page: Flow<Page> = request.flatMapLatest { current ->
        pages(current.query, current.visible)
            .map<List<Document>, Page> { Page.Ready(it) }
            .onStart { emit(Page.Loading) }
            .catch { emit(Page.Failed(it.message ?: LOAD_ERROR)) }
    }

    private val total: Flow<Int> = request.flatMapLatest { counts(it.query) }

    val uiState: StateFlow<LibraryUiState> = combine(
        page, total, request, viewMode, selected,
    ) { page, total, current, mode, selection ->
        LibraryUiState(
            documents = (page as? Page.Ready)?.documents.orEmpty(),
            totalCount = total,
            query = current.query,
            viewMode = mode,
            selectedIds = selection,
            isLoading = page is Page.Loading,
            errorMessage = (page as? Page.Failed)?.message,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    fun setViewMode(mode: LibraryViewMode) {
        viewMode.value = mode
    }

    fun toggleSelection(id: String) = selected.update { ids ->
        if (id in ids) ids - id else ids + id
    }

    fun clearSelection() {
        selected.value = emptySet()
    }

    companion object {
        const val PAGE_SIZE = 30
        const val LOAD_ERROR = "Could not load the library"
    }
}
