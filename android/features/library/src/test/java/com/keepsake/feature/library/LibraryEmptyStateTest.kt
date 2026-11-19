package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryEmptyStateTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `explains an empty library without inventing documents`() {
        compose.setContent {
            KeepsakeTheme { LibraryEmptyState(LibraryEmptyReason.NO_DOCUMENTS, onClearFilters = {}) }
        }

        compose.onNodeWithText("Your library is empty").assertExists()
    }

    @Test
    fun `offers to clear filters when a filter hides everything`() {
        var cleared = false
        compose.setContent {
            KeepsakeTheme { LibraryEmptyState(LibraryEmptyReason.NO_MATCHES, onClearFilters = { cleared = true }) }
        }

        compose.onNodeWithText("No documents match").assertExists()
        compose.onNodeWithText("Clear filters").performClick()

        assertTrue(cleared)
    }
}
