package com.keepsake.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class KeepsakeNavHostTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun switchesBetweenPrimaryDestinations() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) { KeepsakeNavHost(startDestination = LibraryRoute) }
        }

        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
        compose.onNodeWithText("Search").performClick()
        compose.onNodeWithText("Find anything you kept.").assertIsDisplayed()
        compose.onNodeWithText("Search").assertIsSelected()
        compose.onNodeWithText("Timeline").performClick()
        compose.onNodeWithText("See your documents in time.").assertIsDisplayed()
        compose.onNodeWithText("Assistant").performClick()
        compose.onNodeWithText("Ask your archive.").assertIsDisplayed()
    }

    @Test
    fun backReturnsToThePreviousDestination() {
        compose.setContent {
            KeepsakeTheme(darkTheme = true) { KeepsakeNavHost(startDestination = LibraryRoute) }
        }
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
    }
}
