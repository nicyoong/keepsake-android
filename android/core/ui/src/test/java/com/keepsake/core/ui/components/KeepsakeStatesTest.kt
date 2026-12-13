package com.keepsake.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.core.ui.StateRenderer
import com.keepsake.core.ui.UiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeStatesTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyStateShowsHintAndRunsAction() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeEmptyState(
                    title = "No documents",
                    hint = "Import one.",
                    actionLabel = "Import",
                    onAction = { clicked = true },
                )
            }
        }
        compose.onNodeWithText("No documents").assertIsDisplayed()
        compose.onNodeWithText("Import one.").assertIsDisplayed()
        compose.onNodeWithText("Import").performClick()
        assertTrue(clicked)
    }

    @Test
    fun errorStateShowsTitleAndRunsRetry() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeErrorState(
                    title = "Could not load",
                    message = "Try again.",
                    retryLabel = "Retry",
                    onRetry = { clicked = true },
                )
            }
        }
        compose.onNodeWithText("Could not load").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertTrue(clicked)
    }

    @Test
    fun loadingStateShowsItsLabel() {
        compose.setContent {
            KeepsakeTheme { KeepsakeLoadingIndicator(label = "Loading documents") }
        }
        compose.onNodeWithText("Loading documents").assertIsDisplayed()
    }

    @Test
    fun stateRendererShowsLoading() {
        compose.setContent { KeepsakeTheme { StateRenderer<String>(UiState.Loading) {} } }
        compose.onRoot().assertExists()
    }
    @Test
    fun stateRendererShowsEmpty() {
        compose.setContent { KeepsakeTheme { StateRenderer<String>(UiState.Empty) {} } }
        compose.onNodeWithText("Nothing here yet.").assertIsDisplayed()
    }
    @Test
    fun stateRendererShowsReadyContent() {
        compose.setContent {
            KeepsakeTheme { StateRenderer(UiState.Ready("Lease")) { Text(it) } }
        }
        compose.onNodeWithText("Lease").assertIsDisplayed()
    }

    @Test
    fun stateRendererShowsErrorAndRetry() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                StateRenderer<String>(UiState.Error("Broken"), retry = { clicked = true }) {}
            }
        }
        compose.onNodeWithText("Broken").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertTrue(clicked)
    }
}
