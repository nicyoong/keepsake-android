package com.keepsake.app.home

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
class HomeActivitySectionTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyStateIsShownForANewUser() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) { HomeActivitySection(state = HomeUiState()) }
        }

        compose.onNodeWithText("Recent activity").assertIsDisplayed()
        compose.onNodeWithText("No activity yet").assertIsDisplayed()
    }

    @Test
    fun rendersStateProvidedRows() {
        val state = HomeUiState(
            recentActivity = listOf(HomeActivity(title = "Lease renewal", timestamp = "Today")),
        )
        compose.setContent {
            KeepsakeTheme(darkTheme = true) { HomeActivitySection(state = state) }
        }

        compose.onNodeWithText("Lease renewal").assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed()
    }
}
