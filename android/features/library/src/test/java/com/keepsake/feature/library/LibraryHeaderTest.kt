package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryHeaderTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the count and forwards every action`() {
        var toggled = 0
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                LibraryHeader(
                    totalCount = 3,
                    viewMode = LibraryViewMode.LIST,
                    isSearchOpen = false,
                    onToggleSearch = { toggled++ },
                    onToggleViewMode = { toggled++ },
                    onOpenFilters = { toggled++ },
                    onImport = { toggled++ },
                )
            }
        }

        compose.onNodeWithText("3 documents").assertExists()
        compose.onNodeWithContentDescription("Search library").performClick()
        compose.onNodeWithContentDescription("Show grid").performClick()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithContentDescription("Import documents").performClick()

        assertEquals(4, toggled)
    }
}
