package com.keepsake.feature.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchResult
import com.keepsake.domain.search.SearchSnippet
import com.keepsake.domain.search.SnippetSegment
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun result(id: String = "d1") = SearchResult(
        documentId = id,
        title = "Lease agreement",
        fileName = "lease.pdf",
        type = DocType.PDF,
        state = IngestState.READY,
        snippet = SearchSnippet(
            listOf(
                SnippetSegment("The ", false),
                SnippetSegment("Acme", true),
                SnippetSegment(" lease starts today.", false),
            ),
        ),
        page = 3,
        chunkId = "c1",
        category = SearchCategory.TEXT,
        score = -1.0,
        createdAt = 1L,
    )

    private fun render(
        state: SearchUiState,
        onQueryChange: (String) -> Unit = {},
        onOpen: (SearchResult) -> Unit = {},
        onClearHistory: () -> Unit = {},
    ) {
        compose.setContent {
            KeepsakeTheme {
                SearchScreen(
                    state = state,
                    onQueryChange = onQueryChange,
                    onSubmit = {},
                    onClearQuery = {},
                    onOpenResult = onOpen,
                    onLoadMore = {},
                    onRetry = {},
                    onClearFilters = {},
                    onToggleType = {},
                    onToggleState = {},
                    onToggleCategory = {},
                    onDateRangeChange = {},
                    onTagChange = {},
                    onPersonChange = {},
                    onOrganizationChange = {},
                    onUseHistory = {},
                    onDeleteHistory = {},
                    onClearHistory = onClearHistory,
                )
            }
        }
    }

    @Test
    fun `the field reports every typed change`() {
        val typed = mutableListOf<String>()
        render(SearchUiState(), onQueryChange = { typed += it })

        compose.onNodeWithText("Words, phrases, people").performTextInput("acme")
        compose.waitForIdle()

        assertEquals(listOf("acme"), typed)
    }

    @Test
    fun `results show the title snippet and page and open the document`() {
        val opened = mutableListOf<String>()
        render(SearchUiState(query = "acme", hasSearched = true, results = listOf(result())), onOpen = {
            opened += it.documentId
        })

        compose.onNodeWithText("Lease agreement").assertIsDisplayed()
        compose.onNodeWithText("The Acme lease starts today.").assertIsDisplayed()
        compose.onNodeWithText("Page 3").assertIsDisplayed()
        compose.onNodeWithText("Lease agreement").performClick()
        compose.waitForIdle()

        assertEquals(listOf("d1"), opened)
    }

    @Test
    fun `an empty archive explains why nothing is searchable`() {
        render(SearchUiState(indexedDocuments = 0))

        compose.onNodeWithText("Search your archive").assertIsDisplayed()
        compose.onNodeWithText("Documents become searchable after their text is extracted.")
            .assertIsDisplayed()
    }

    @Test
    fun `an invalid query shows its message`() {
        render(SearchUiState(query = "open", hasSearched = true, invalidMessage = "Close the quoted phrase"))

        compose.onNodeWithText("Close the quoted phrase").assertIsDisplayed()
    }

    @Test
    fun `no matches is distinct from the initial state`() {
        render(SearchUiState(query = "zzz", hasSearched = true))

        compose.onNodeWithText("No matches").assertIsDisplayed()
    }

    @Test
    fun `recent searches are offered and can be cleared`() {
        var cleared = false
        render(
            SearchUiState(history = listOf(SearchHistoryEntry("h1", "acme invoice", 1L))),
            onClearHistory = { cleared = true },
        )

        compose.onNodeWithText("acme invoice").assertIsDisplayed()
        compose.onNodeWithText("Clear all").performClick()
        compose.waitForIdle()

        assertEquals(true, cleared)
    }

    @Test
    fun `the filter dialog opens with every filter group`() {
        render(SearchUiState(indexedDocuments = 2))

        compose.onNodeWithText("Filters").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Document type").assertExists()
        compose.onNodeWithText("Processing status").assertExists()
        compose.onNodeWithText("Content").assertExists()
        compose.onNodeWithText("Done").assertExists()
    }

    @Test
    fun `an active filter count is visible`() {
        render(
            SearchUiState(
                filter = com.keepsake.domain.search.SearchFilter(types = setOf(DocType.PDF)),
            ),
        )

        compose.onNodeWithText("Filters (1)").assertIsDisplayed()
        compose.onNodeWithText("Clear filters").assertIsDisplayed()
    }
}
