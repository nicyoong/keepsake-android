package com.keepsake.core.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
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

@RunWith(AndroidJUnit4::class)
class KeepsakeSnackbarTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun snackbarRunsItsAction() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeSnackbar(
                    message = "Document indexed",
                    actionLabel = "Undo",
                    onAction = { clicked = true },
                )
            }
        }
        compose.onNodeWithText("Document indexed").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()
        assertTrue(clicked)
    }

    @Test
    fun snackbarRunsItsDismissAction() {
        var dismissed = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeSnackbar(
                    message = "Document indexed",
                    dismissLabel = "Close",
                    onDismiss = { dismissed = true },
                )
            }
        }
        compose.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun snackbarHostRendersAMessage() {
        val hostState = SnackbarHostState()
        compose.setContent {
            KeepsakeTheme {
                LaunchedEffect(Unit) { hostState.showSnackbar("Saved") }
                KeepsakeSnackbarHost(hostState)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Saved").assertIsDisplayed()
    }
}
