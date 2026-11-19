package com.keepsake.feature.library

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.ui.KeepsakeTheme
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
    fun `a selected document is marked in the grid`() {
        compose.setContent {
            KeepsakeTheme {
                LibraryDocumentGrid(listOf(lease), setOf("d1"), {}, {})
            }
        }

        compose.onNodeWithText("Lease 2024").assertIsSelected()
    }
}
