package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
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
class LibrarySelectionBarTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the count and forwards both actions`() {
        var cleared = false
        var deleted = false
        compose.setContent {
            KeepsakeTheme {
                LibrarySelectionBar(
                    count = 2,
                    onClear = { cleared = true },
                    onDelete = { deleted = true },
                )
            }
        }

        compose.onNodeWithText("2 selected").assertExists()
        compose.onNodeWithText("Clear").performClick()
        compose.onNodeWithText("Delete").performClick()

        assertEquals(true, cleared)
        assertEquals(true, deleted)
    }
}
