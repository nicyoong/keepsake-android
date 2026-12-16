package com.keepsake.feature.answer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.assistant.AiProcessingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantSettingsPanelTest {
    @get:Rule val compose = createComposeRule()
    @Test
    fun `settings panel edits provider, retention and excluded documents`() {
        var provider: String? = null
        var retention: Int? = null
        var excluded: String? = null
        val document = Document("d1", "hash", "policy.pdf", DocType.PDF, 1L, title = "Policy A")
        val policy = AiProcessingPolicy(allowRemoteProcessing = true, providerId = "remote", retentionDays = 30)
        compose.setContent {
            KeepsakeTheme {
                AssistantSettingsPanel(policy, listOf(document), {}, { provider = it }, { retention = it }, { excluded = it }, {})
            }
        }
        compose.onNodeWithText("Allow remote processing").assertIsDisplayed()
        compose.onNodeWithText("Selected document snippets may be sent to remote. This is not end to end encrypted.").assertIsDisplayed()
        compose.onNodeWithText("remote").performTextReplacement("private-llm")
        compose.onNodeWithText("+7 days").performClick()
        compose.onNodeWithText("Policy A").performClick()
        assertEquals("private-llm", provider); assertEquals(37, retention); assertEquals("d1", excluded); assertTrue(policy.disclosure.contains("remote"))
    }
}
