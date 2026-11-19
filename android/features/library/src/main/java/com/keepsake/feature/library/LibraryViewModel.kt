package com.keepsake.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.model.Document
import com.keepsake.domain.library.LibraryQuery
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

/**
 * Owns the library screen. Sorting, filtering and paging are query state, so the
 * database produces each page and the screen never sorts a full collection.
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val pages: ObserveLibraryPage,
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

    private val page: Flow<Page> = request.flatMapLatest { current ->
        pages(current.query, current.visible)
            .map<List<Document>, Page> { Page.Ready(it) }
            .onStart { emit(Page.Loading) }
            .catch { emit(Page.Failed(it.message ?: LOAD_ERROR)) }
    }

    val uiState: StateFlow<LibraryUiState> = combine(page, request) { page, current ->
        LibraryUiState(
            documents = (page as? Page.Ready)?.documents.orEmpty(),
            query = current.query,
            isLoading = page is Page.Loading,
            errorMessage = (page as? Page.Failed)?.message,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    companion object {
        const val PAGE_SIZE = 30
        const val LOAD_ERROR = "Could not load the library"
    }
}
