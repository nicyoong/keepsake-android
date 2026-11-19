package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.library.LibrarySort
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibrarySortMenuTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `choosing an order reports it`() {
        var chosen: LibrarySort? = null
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                LibrarySortMenu(sort = LibrarySort.RECENT, onSortSelected = { chosen = it })
            }
        }

        compose.onNodeWithText("Sort: Recently added").performClick()
        compose.onNodeWithText("Name A to Z").performClick()

        assertEquals(LibrarySort.NAME_ASC, chosen)
    }
}
