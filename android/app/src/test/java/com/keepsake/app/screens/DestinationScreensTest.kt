package com.keepsake.app.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DestinationScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(screen: @Composable () -> Unit) {
        compose.setContent { KeepsakeTheme(darkTheme = false) { screen() } }
    }

    @Test
    fun libraryShowsPurposeAndEmptyState() {
        show { LibraryScreen() }
        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
        compose.onNodeWithText("Your library is empty").assertIsDisplayed()
    }

    @Test
    fun searchShowsPurposeAndEmptyState() {
        show { SearchScreen() }
        compose.onNodeWithText("Find anything you kept.").assertIsDisplayed()
                compose.onNodeWithText("Nothing to search yet").assertIsDisplayed()
    }

    @Test
    fun timelineShowsPurposeAndEmptyState() {
        show { TimelineScreen() }
        compose.onNodeWithText("See your documents in time.").assertIsDisplayed()
        compose.onNodeWithText("No dates yet").assertIsDisplayed()
    }

    @Test
    fun assistantShowsPurposeAndEmptyState() {
        show { AssistantScreen() }
        compose.onNodeWithText("Ask your archive.").assertIsDisplayed()
        compose.onNodeWithText("The assistant is not ready").assertIsDisplayed()
    }
}
