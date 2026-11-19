package com.keepsake.app.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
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
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class KeepsakeShellTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsBrandSelectedDestinationAndContent() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                KeepsakeShell(destination = TopDestination.Home, onDestinationSelected = {}) {
                    Text("Screen content")
                }
            }
        }

        compose.onNodeWithText("Keepsake").assertIsDisplayed()
        compose.onNodeWithText("Screen content").assertIsDisplayed()
        compose.onNodeWithText("Home").assertIsSelected()
    }

    @Test
    fun reportsTheTappedDestination() {
        var selected: TopDestination? = null
        compose.setContent {
            KeepsakeTheme(darkTheme = true) {
                KeepsakeShell(
                    destination = TopDestination.Home,
                    onDestinationSelected = { selected = it },
                ) { }
            }
        }

        compose.onNodeWithText("Library").performClick()

        assertEquals(TopDestination.Library, selected)
    }
}
