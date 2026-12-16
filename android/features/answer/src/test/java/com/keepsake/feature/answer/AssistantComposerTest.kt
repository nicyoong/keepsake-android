package com.keepsake.feature.answer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantComposerTest {
    @get:Rule val compose = createComposeRule()
    @Test
    fun `composer shows provisional text, cancel and retry states`() {
        var cancelled = false
        var retried = false
        var sent = false
        val state = AssistantUiState(isStreaming = true, streamingText = "Draft answer [1]", retrievalStatus = "Searching keyword search", errorMessage = "Provider unavailable", canRetry = true)
        val current = mutableStateOf(state)
        compose.setContent { KeepsakeTheme { AssistantComposer(current.value, { current.value = current.value.copy(input = it) }, { sent = true }, { cancelled = true }, { retried = true }, {}) } }
        compose.onNodeWithText("Provisional answer. Evidence validation is still running.").assertIsDisplayed()
        compose.onNodeWithText("Searching keyword search").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(retried); assertTrue(cancelled); assertTrue(!sent)
        current.value = AssistantUiState(input = "When?")
        compose.onNodeWithText("Send").performClick()
        assertTrue(sent)
    }
}
