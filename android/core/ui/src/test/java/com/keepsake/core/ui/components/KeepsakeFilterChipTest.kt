package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeFilterChipTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun filterChipExposesSelection() {
        var clicks = 0
        compose.setContent {
            KeepsakeTheme {
                Column {
                    KeepsakeFilterChip("PDF", selected = true, onClick = { clicks++ })
                    KeepsakeFilterChip("Notes", selected = false, onClick = { clicks++ })
                }
            }
        }

        compose.onNodeWithText("PDF").assertIsSelected()
        compose.onNodeWithText("Notes").assertIsNotSelected()
        compose.onNodeWithText("Notes").performClick()
        assertEquals(1, clicks)
    }
}
