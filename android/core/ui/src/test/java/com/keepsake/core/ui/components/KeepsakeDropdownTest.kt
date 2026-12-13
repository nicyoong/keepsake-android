package com.keepsake.core.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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

@RunWith(AndroidJUnit4::class)
class KeepsakeDropdownTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun dropdownOpensAndReportsASelection() {
        var selected = ""
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDropdown(
                    value = "PDF",
                    options = listOf("PDF", "Markdown"),
                    onSelect = { selected = it },
                    label = "Document type",
                )
            }
        }
        compose.onNodeWithContentDescription("Document type, PDF").performClick()
        compose.onNodeWithText("Markdown").assertIsDisplayed()
        compose.onNodeWithText("Markdown").performClick()
        assertEquals("Markdown", selected)
    }

    @Test
    fun aDisabledDropdownCannotOpen() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDropdown(
                    value = "PDF",
                    options = listOf("PDF"),
                    onSelect = {},
                    enabled = false,
                )
            }
        }
        compose.onNodeWithText("PDF").assertIsNotEnabled()
    }
}
