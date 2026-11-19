package com.keepsake.app.home

import androidx.compose.ui.test.assertIsDisplayed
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
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(darkTheme: Boolean, onSearch: () -> Unit = {}) {
        compose.setContent {
            KeepsakeTheme(darkTheme = darkTheme) {
                HomeScreen(state = HomeUiState(), onSearch = onSearch)
            }
        }
    }

    @Test
    fun showsAnHonestEmptyHomeInLight() {
        show(darkTheme = false)

                compose.onNodeWithText("Welcome back").assertIsDisplayed()
        compose.onNodeWithText("Quick actions").assertIsDisplayed()
        compose.onNodeWithText("No activity yet").assertExists()
        compose.onNodeWithText("Saved documents").assertExists()
    }

    @Test
    fun searchActionWorksInDarkTheme() {
        var searched = false
        show(darkTheme = true, onSearch = { searched = true })

        compose.onNodeWithText("Search").performClick()

        assertTrue(searched)
    }
}
