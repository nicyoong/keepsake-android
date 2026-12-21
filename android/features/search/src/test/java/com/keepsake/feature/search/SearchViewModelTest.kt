package com.keepsake.feature.search

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.search.IndexReport
import com.keepsake.domain.search.SearchCursor
import com.keepsake.domain.search.SearchDocuments
import com.keepsake.domain.search.SearchFilter
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchHistoryRepository
import com.keepsake.domain.search.SearchPage
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import com.keepsake.domain.search.SearchSnippet
import com.keepsake.domain.search.SnippetSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `typing is debounced into one search for the final text`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("ac")
        advanceTimeBy(100)
        viewModel.setQuery("acme")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()

        assertEquals(1, repository.requests.size)
        assertEquals(listOf("acme"), repository.requests.single().query.terms)
        assertEquals(listOf("d-acme"), viewModel.uiState.value.results.map { it.documentId })
        assertTrue(viewModel.uiState.value.hasSearched)
    }

    @Test
    fun `an empty query clears without touching the database`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("")
        advanceUntilIdle()

        assertEquals(0, repository.requests.size)
        assertTrue(viewModel.uiState.value.showInitial)
    }

    @Test
    fun `an invalid query is reported and never searched`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("-draft")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()

        assertEquals(0, repository.requests.size)
        assertEquals("Add a word to search for", viewModel.uiState.value.invalidMessage)
    }

    @Test
    fun `changing a filter searches again with the filter`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("acme")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()
        viewModel.toggleType(DocType.PDF)
        advanceUntilIdle()

        assertEquals(2, repository.requests.size)
        assertEquals(setOf(DocType.PDF), repository.requests.last().filter.types)
    }

    @Test
    fun `loading more appends a page without repeating a document`() = runTest(dispatcher) {
        val repository = FakeSearchRepository(pages = 2)
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("acme")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canLoadMore)

        viewModel.loadMore()
        advanceUntilIdle()

        val ids = viewModel.uiState.value.results.map { it.documentId }
        assertEquals(ids.distinct(), ids)
        assertEquals(listOf("d-acme", "d-acme-2"), ids)
    }

    @Test
    fun `submitting records the query in history`() = runTest(dispatcher) {
        val history = FakeHistoryRepository()
        val viewModel = viewModel(FakeSearchRepository(), history)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("  Acme invoice  ")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("Acme invoice"), history.recorded)
    }

    @Test
    fun `a recent query is reused and searched`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val history = FakeHistoryRepository()
        val viewModel = viewModel(repository, history)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.useHistory(SearchHistoryEntry("h1", "lease", 1L))
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()

        assertEquals("lease", viewModel.uiState.value.query)
        assertEquals(listOf("lease"), repository.requests.single().query.terms)
    }

    @Test
    fun `clearing filters resets every dimension`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSearchRepository())
        collect(viewModel)
        advanceUntilIdle()

        viewModel.toggleType(DocType.PDF)
        viewModel.toggleState(IngestState.READY)
        viewModel.clearFilters()
        advanceUntilIdle()

        assertEquals(SearchFilter(), viewModel.uiState.value.filter)
    }

    @Test
    fun `deleting and clearing history calls the store`() = runTest(dispatcher) {
        val history = FakeHistoryRepository()
        val viewModel = viewModel(FakeSearchRepository(), history)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.deleteHistory("h1")
        viewModel.clearHistory()
        advanceUntilIdle()

        assertEquals(listOf("h1"), history.deleted)
        assertTrue(history.cleared)
    }

    @Test
    fun `opening a result records history and emits a document event`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        val history = FakeHistoryRepository()
        val viewModel = viewModel(repository, history)
        collect(viewModel)
        advanceUntilIdle()
        viewModel.setQuery("acme")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()

        val event = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            viewModel.events.first()
        }
        viewModel.open(viewModel.uiState.value.results.single())
        advanceUntilIdle()

        val opened = event.await() as SearchUiEvent.OpenDocument
        assertEquals("d-acme", opened.documentId)
        assertEquals(2, opened.page)
        assertEquals("acme", opened.highlight)
        assertEquals(listOf("acme"), history.recorded)
    }

    @Test
    fun `retry repeats a failed search`() = runTest(dispatcher) {
        val repository = FakeSearchRepository()
        repository.failNext = true
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setQuery("acme")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        advanceUntilIdle()
        assertEquals("Search is unavailable right now", viewModel.uiState.value.errorMessage)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.errorMessage)
        assertEquals(2, repository.requests.size)
        assertTrue(viewModel.uiState.value.results.isNotEmpty())
    }

    private fun TestScope.collect(viewModel: SearchViewModel) {
        backgroundScope.launch(dispatcher) { viewModel.uiState.collect() }
    }

    private fun viewModel(
        repository: FakeSearchRepository,
        history: FakeHistoryRepository = FakeHistoryRepository(),
    ) = SearchViewModel(
        SearchDocuments(repository),
        repository,
        history,
    )
}

private class FakeSearchRepository(
    private val pages: Int = 1,
) : SearchRepository {
    val requests = mutableListOf<SearchRequest>()
    var failNext = false

    override suspend fun search(request: SearchRequest): SearchPage {
        requests += request
        if (failNext) {
            failNext = false
            error("db down")
        }

        val base = request.query.terms.firstOrNull() ?: "result"
        val pageIndex = requests.size
        val id = if (pageIndex > 1) "d-$base-2" else "d-$base"
        val result = SearchResult(
            documentId = id,
            title = "Title $base",
            fileName = "$base.pdf",
            type = DocType.PDF,
            state = IngestState.READY,
            snippet = SearchSnippet(listOf(SnippetSegment("a $base snippet", true))),
            page = 2,
            chunkId = "chunk-$id",
            category = com.keepsake.domain.search.SearchCategory.TEXT,
            score = -1.0,
            createdAt = 1L,
        )
        val hasMore = pages > 1 && pageIndex < pages
        return SearchPage(
            results = listOf(result),
            next = SearchCursor(-1.0, pageIndex.toLong()).takeIf { hasMore },
            hasMore = hasMore,
        )
    }

    override suspend fun reindexDocument(documentId: String): Boolean = true
    override suspend fun removeDocument(documentId: String) = Unit
    override suspend fun rebuild(): IndexReport = IndexReport(0, 0, 0, 0)
    override suspend fun diagnose(): IndexReport = IndexReport(0, 0, 0, 0)
    override suspend fun indexedDocumentCount(): Int = 4
    override suspend fun filterOptions(): SearchFilterOptions = SearchFilterOptions()
}

private class FakeHistoryRepository : SearchHistoryRepository {
    val recorded = mutableListOf<String>()
    val deleted = mutableListOf<String>()
    var cleared = false
    private val entries = MutableStateFlow<List<SearchHistoryEntry>>(emptyList())

    override fun observeRecent() = entries

    override suspend fun record(query: String, at: Long): Boolean {
        recorded += query.trim()
        return true
    }

    override suspend fun delete(id: String): Boolean {
        deleted += id
        entries.value = entries.value.filterNot { it.id == id }
        return true
    }

    override suspend fun clear() {
        cleared = true
        entries.value = emptyList()
    }
}
