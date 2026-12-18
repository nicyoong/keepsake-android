package com.keepsake.app.automation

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
class AutomationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `empty automation screen explains the next step and adds a template`() {
        var added = false
        compose.setContent {
            KeepsakeTheme {
                AutomationScreen(AutomationUiState(), AutomationActions(addTemplate = { added = true }))
            }
        }
        compose.onNodeWithText("Automation").assertExists()
        compose.onNodeWithText("No rules yet. Add a template to start.").assertExists()
        compose.onNodeWithText("Invoice due").performClick()
        assertEquals(true, added)
    }
}
