package com.keepsake.core.ui.components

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
class KeepsakeBottomNavigationTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bottomNavigationReportsSelection() {
        var selected = 0
        compose.setContent {
            KeepsakeTheme {
                KeepsakeBottomNavigation(
                    destinations = KeepsakeDestinations.primary,
                    selectedIndex = selected,
                    onSelected = { selected = it },
                )
            }
        }

        compose.onNodeWithText("Library").performClick()
        assertEquals(1, selected)
    }
}
