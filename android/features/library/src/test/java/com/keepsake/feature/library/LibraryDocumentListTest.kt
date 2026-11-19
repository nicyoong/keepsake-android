package com.keepsake.feature.library

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.library.LibrarySort
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryDocumentListTest {

    @get:Rule
    val compose = createComposeRule()

    private val lease = Document("d1", "", "lease.pdf", DocType.PDF, 1L, title = "Lease 2024")

    @Test
    fun `a row reports the document it represents`() {
        var opened: String? = null
        compose.setContent {
            KeepsakeTheme {
                LibraryDocumentList(listOf(lease), emptySet(), { opened = it.id }, {})
            }
        }

        compose.onNodeWithText("Lease 2024").performClick()

        assertEquals("d1", opened)
    }

    @Test
    fun `the screen shows content and its count`() {
        val state = LibraryUiState(listOf(lease), totalCount = 1, isLoading = false)
        compose.setContent { KeepsakeTheme { LibraryScreen(state) } }

        compose.onNodeWithText("Lease 2024").assertExists()
        compose.onNodeWithText("1 document").assertExists()
    }

    @Test
    fun `the screen reports a chosen category and sort`() {
        var type: DocType? = null
        var sort: LibrarySort? = null
        val state = LibraryUiState(listOf(lease), totalCount = 1, isLoading = false)
        compose.setContent {
            KeepsakeTheme {
                LibraryScreen(state, onTypeChange = { type = it }, onSortChange = { sort = it })
            }
        }

        compose.onNodeWithText("Image").performScrollTo().performClick()
        compose.onNodeWithText("Sort: Recently added").performClick()
        compose.onNodeWithText("Oldest first").performClick()

        assertEquals(DocType.IMG, type)
        assertEquals(LibrarySort.OLDEST, sort)
    }

    @Test
    fun `the screen toggles grid mode and opens the search field`() {
        var mode: LibraryViewMode? = null
        var query = ""
        val state = LibraryUiState(listOf(lease), totalCount = 1, isLoading = false)
        compose.setContent {
            KeepsakeTheme {
                LibraryScreen(
                    state,
                    onSearchChange = { query = it },
                    onViewModeChange = { mode = it },
                )
            }
        }

        compose.onNodeWithContentDescription("Show grid").performClick()
        compose.onNodeWithContentDescription("Search library").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("lease")

        assertEquals(LibraryViewMode.GRID, mode)
        assertEquals("lease", query)
    }

    @Test
    fun `the screen confirms before deleting a selection`() {
        var deleted = false
        val state = LibraryUiState(
            documents = listOf(lease),
            totalCount = 1,
            isLoading = false,
            selectedIds = setOf("d1"),
        )
        compose.setContent {
            KeepsakeTheme { LibraryScreen(state, onDeleteSelected = { deleted = true }) }
        }

        compose.onNodeWithText("1 selected").assertExists()
        compose.onAllNodesWithText("Delete")[0].performClick()
        compose.onAllNodesWithText("Delete")[1].performClick()

        assertEquals(true, deleted)
    }

    @Test
    fun `the screen opens the filter dialog`() {
        val state = LibraryUiState(listOf(lease), totalCount = 1, isLoading = false)
        compose.setContent { KeepsakeTheme { LibraryScreen(state) } }

        compose.onNodeWithContentDescription("Filters").performClick()

        compose.onNodeWithText("Document type").assertExists()
    }

    @Test
    fun `a selected document is marked in the grid`() {
        compose.setContent {
            KeepsakeTheme {
                LibraryDocumentGrid(listOf(lease), setOf("d1"), {}, {})
            }
        }

        compose.onNodeWithText("Lease 2024").assertIsSelected()
    }
}
