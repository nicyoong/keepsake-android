package com.keepsake.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchCursor
import com.keepsake.domain.search.SearchDocuments
import com.keepsake.domain.search.SearchFilter
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchHistoryRepository
import com.keepsake.domain.search.SearchOutcome
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One rendered page state. Kept separate so a new query resets paging atomically. */
private data class PageOutcome(
    val results: List<SearchResult> = emptyList(),
    val cursor: SearchCursor? = null,
    val hasMore: Boolean = false,
    val hasSearched: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val invalidMessage: String? = null,
    val errorMessage: String? = null,
)

sealed interface SearchUiEvent {
    data class OpenDocument(
        val documentId: String,
        val page: Int?,
        val chunkId: String?,
        val highlight: String?,
    ) : SearchUiEvent
}

/**
 * Owns search input, filters, paging and history. Typing is debounced and a new
 * query cancels the previous database read, so one keystroke never starts a
 * search that keeps running after the text changed.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchDocuments: SearchDocuments,
    private val repository: SearchRepository,
    private val history: SearchHistoryRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(SearchFilter())
    private val dateRange = MutableStateFlow(LibraryDateRange.ANY)
    private val page = MutableStateFlow(PageOutcome())
    private val options = MutableStateFlow(SearchFilterOptions())
    private val indexed = MutableStateFlow(0)
    private val _events = Channel<SearchUiEvent>(Channel.BUFFERED)

    /** One shot navigation requests, consumed by the screen entry. */
    val events: Flow<SearchUiEvent> = _events.receiveAsFlow()

    @OptIn(FlowPreview::class)
    private val trigger = combine(
        query.debounce(DEBOUNCE_MS).distinctUntilChanged(),
        filters,
    ) { text, filter -> text to filter }.distinctUntilChanged()

    private val content = combine(query, filters, dateRange, page, options) { text, filter, range, outcome, loaded ->
        SearchUiState(
            query = text,
            filter = filter,
            dateRange = range,
            results = outcome.results,
            options = loaded,
            hasSearched = outcome.hasSearched,
            isSearching = outcome.isSearching,
            isLoadingMore = outcome.isLoadingMore,
            canLoadMore = outcome.hasMore,
            invalidMessage = outcome.invalidMessage,
            errorMessage = outcome.errorMessage,
        )
    }

    val uiState: StateFlow<SearchUiState> = combine(
        content,
        indexed,
        history.observeRecent(),
    ) { state, count, recent ->
        state.copy(indexedDocuments = count, history = recent)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        viewModelScope.launch {
            trigger.collectLatest { (text, filter) -> runSearch(text, filter) }
        }
        viewModelScope.launch {
            options.value = runCatching { repository.filterOptions() }.getOrDefault(SearchFilterOptions())
        }
        viewModelScope.launch {
            indexed.value = runCatching { repository.indexedDocumentCount() }.getOrDefault(0)
        }
    }

    fun setQuery(text: String) {
        query.value = text
        if (text.isBlank()) page.value = PageOutcome()
    }

    fun submit() {
        val text = query.value.trim()
        if (text.isEmpty()) return
        viewModelScope.launch { history.record(text, System.currentTimeMillis()) }
    }

    fun clearQuery() {
        query.value = ""
        page.value = PageOutcome()
    }

    fun retry() {
        viewModelScope.launch { runSearch(query.value, filters.value) }
    }

    fun loadMore() {
        val current = page.value
        val cursor = current.cursor ?: return
        if (current.isLoadingMore || !current.hasMore || current.isSearching) return
        val text = query.value
        val filter = filters.value
        page.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val outcome = searchDocuments(text, filter, cursor)
            if (query.value != text || filters.value != filter) return@launch
            if (outcome is SearchOutcome.Results) {
                val seen = page.value.results.mapTo(HashSet()) { it.documentId }
                page.update {
                    it.copy(
                        results = it.results + outcome.page.results.filterNot { result ->
                            !seen.add(result.documentId)
                        },
                        cursor = outcome.page.next,
                        hasMore = outcome.page.hasMore,
                        isLoadingMore = false,
                    )
                }
            } else {
                page.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun open(result: SearchResult) {
        val text = query.value.trim()
        if (text.isNotEmpty()) {
            viewModelScope.launch { history.record(text, System.currentTimeMillis()) }
        }
        val parsed = SearchQueryParser.parse(text)
        val highlight = (parsed as? ParsedSearchQuery.Valid)?.let {
            it.phrases.firstOrNull() ?: it.terms.firstOrNull()
        }
        viewModelScope.launch {
            _events.send(SearchUiEvent.OpenDocument(result.documentId, result.page, result.chunkId, highlight))
        }
    }

    fun useHistory(entry: SearchHistoryEntry) {
        query.value = entry.query
        submit()
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch { history.delete(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    fun setDateRange(range: LibraryDateRange) {
        dateRange.value = range
        filters.update {
            it.copy(createdFrom = range.startFrom(System.currentTimeMillis()), createdTo = null)
        }
    }

    fun toggleType(type: DocType) = filters.update { it.copy(types = it.types.toggle(type)) }

    fun toggleState(state: IngestState) = filters.update { it.copy(states = it.states.toggle(state)) }

    fun toggleCategory(category: SearchCategory) =
        filters.update { it.copy(categories = it.categories.toggle(category)) }

    fun setTag(id: String?) = filters.update { it.copy(tagId = id) }

    fun setPerson(id: String?) = filters.update { it.copy(personEntityId = id) }

    fun setOrganization(id: String?) = filters.update { it.copy(organizationEntityId = id) }

    fun clearFilters() {
        filters.value = SearchFilter()
        dateRange.value = LibraryDateRange.ANY
    }

    private suspend fun runSearch(text: String, filter: SearchFilter) {
        if (text.isBlank()) {
            page.value = PageOutcome()
            return
        }
        page.update { it.copy(isSearching = true, invalidMessage = null, errorMessage = null) }
        page.value = when (val outcome = searchDocuments(text, filter)) {
            SearchOutcome.EmptyQuery -> PageOutcome()
            is SearchOutcome.Invalid -> PageOutcome(hasSearched = true, invalidMessage = outcome.message)
            is SearchOutcome.Failed -> PageOutcome(hasSearched = true, errorMessage = outcome.message)
            is SearchOutcome.Results -> PageOutcome(
                results = outcome.page.results,
                cursor = outcome.page.next,
                hasMore = outcome.page.hasMore,
                hasSearched = true,
            )
        }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    companion object {
        const val DEBOUNCE_MS = 250L
    }
}
