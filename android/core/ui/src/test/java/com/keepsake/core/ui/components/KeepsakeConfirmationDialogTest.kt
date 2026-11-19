package com.keepsake.core.ui.components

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
class KeepsakeConfirmationDialogTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun confirmationDialogConfirms() {
        var confirmed = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeConfirmationDialog(
                    title = "Delete document",
                    message = "This cannot be undone.",
                    confirmLabel = "Delete",
                    dismissLabel = "Cancel",
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                    destructive = true,
                )
            }
        }

        compose.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)
    }
}
