package com.keepsake.app.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HomeOverviewTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun newUserSeesNeutralZeros() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) { HomeOverview(state = HomeUiState()) }
        }

        compose.onNodeWithText("Saved documents").assertIsDisplayed()
        compose.onNodeWithText("Recently processed").assertIsDisplayed()
        compose.onNodeWithText("Upcoming events").assertIsDisplayed()
        compose.onAllNodesWithText("0").assertCountEquals(3)
    }

    @Test
    fun countsFollowState() {
        val state = HomeUiState(documentsSaved = 4, recentlyProcessed = 2)
        compose.setContent {
            KeepsakeTheme(darkTheme = true) { HomeOverview(state = state) }
        }

        compose.onNodeWithText("4").assertIsDisplayed()
        compose.onNodeWithText("2").assertIsDisplayed()
    }
}
