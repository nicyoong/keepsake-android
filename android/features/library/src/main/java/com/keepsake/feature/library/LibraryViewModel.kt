package com.keepsake.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.library.LibraryFilter
import com.keepsake.domain.library.LibraryQuery
import com.keepsake.domain.library.LibrarySort
import com.keepsake.domain.usecase.DeleteDocuments
import com.keepsake.domain.usecase.ObserveLibraryCount
import com.keepsake.domain.usecase.ObserveLibraryPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the library screen. Sorting, filtering and paging are query state, so the
 * database produces each page and the screen never sorts a full collection.
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val pages: ObserveLibraryPage,
    private val counts: ObserveLibraryCount,
    private val deleteDocuments: DeleteDocuments,
) : ViewModel() {

    private data class Request(
        val query: LibraryQuery = LibraryQuery(),
        val visible: Int = PAGE_SIZE,
        val attempt: Int = 0,
    )

    private sealed interface Page {
        data object Loading : Page
        data class Ready(val documents: List<Document>) : Page
        data class Failed(val message: String) : Page
    }

    private val request = MutableStateFlow(Request())
    private val viewMode = MutableStateFlow(LibraryViewMode.LIST)
    private val selected = MutableStateFlow<Set<String>>(emptySet())
    private val _events = Channel<LibraryUiEvent>(Channel.BUFFERED)

    /** One-shot outcomes such as a completed deletion. */
    val events: Flow<LibraryUiEvent> = _events.receiveAsFlow()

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

    fun setSearch(text: String) = updateQuery { it.copy(search = text) }

    fun setSort(sort: LibrarySort) = updateQuery { it.copy(sort = sort) }

    fun setType(type: DocType?) = updateFilter { it.copy(type = type) }

    fun setStatus(state: IngestState?) = updateFilter { it.copy(state = state) }

    fun setDateRange(range: LibraryDateRange) = updateFilter { it.copy(dateRange = range) }

    fun clearFilters() = updateQuery { LibraryQuery(search = it.search, sort = it.sort) }

    fun setViewMode(mode: LibraryViewMode) {
        viewMode.value = mode
    }

    fun toggleSelection(id: String) = selected.update { ids ->
        if (id in ids) ids - id else ids + id
    }

    fun clearSelection() {
        selected.value = emptySet()
    }

    fun loadMore() = request.update {
        if (it.visible < MAX_VISIBLE) it.copy(visible = it.visible + PAGE_SIZE) else it
    }

    fun retry() = request.update { it.copy(attempt = it.attempt + 1) }

    fun deleteSelected() {
        val ids = selected.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val result = deleteDocuments(ids, System.currentTimeMillis())
            if (result.isSuccess) {
                selected.value = emptySet()
                _events.send(LibraryUiEvent.Deleted(result.getOrDefault(0)))
            } else {
                _events.send(LibraryUiEvent.DeleteFailed(ids.size))
            }
        }
    }

    private fun updateQuery(transform: (LibraryQuery) -> LibraryQuery) = request.update {
        it.copy(query = transform(it.query), visible = PAGE_SIZE)
    }

    private fun updateFilter(transform: (LibraryFilter) -> LibraryFilter) =
        updateQuery { it.copy(filter = transform(it.filter)) }

    companion object {
        const val PAGE_SIZE = 30
        const val MAX_VISIBLE = 300
        const val LOAD_ERROR = "Could not load the library"
    }
}
