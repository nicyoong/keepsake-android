package com.keepsake.app.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlaceholderScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun rendersPurposeAndEmptyStateInLight() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                PlaceholderScreen(
                    icon = KeepsakeIcons.Library,
                    summary = "Saved knowledge lives here.",
                    detail = "This space is ready for a later milestone.",
                    emptyTitle = "Nothing saved yet",
                    emptyHint = "Your first saved item will appear here.",
                )
            }
        }

        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
        compose.onNodeWithText("Nothing saved yet").assertIsDisplayed()
        compose.onNodeWithText("Your first saved item will appear here.").assertIsDisplayed()
    }
}
