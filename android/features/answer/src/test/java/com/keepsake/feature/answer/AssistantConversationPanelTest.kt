package com.keepsake.feature.answer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.assistant.AssistantConversation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantConversationPanelTest {
    @get:Rule val compose = createComposeRule()
    @Test
    fun `conversation panel selects, renames and deletes saved conversations`() {
        val selected = mutableListOf<String>()
        var renamed: Pair<String, String>? = null
        val conversation = AssistantConversation("c1", "acct-a", "Policy", 1L, 1L)
        compose.setContent {
            KeepsakeTheme {
                AssistantConversationPanel(listOf(conversation), "c1", { selected += it }, {}, { selected += "deleted:$it" }, { id, title -> renamed = id to title }, {})
            }
        }
        compose.onNodeWithText("Active").assertIsDisplayed()
        compose.onNodeWithText("Policy").performClick()
        compose.onNodeWithText("Rename").performClick()
        compose.onAllNodesWithText("Policy")[1].performTextReplacement("Lease renewal")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf("c1", "deleted:c1"), selected)
        assertEquals("c1" to "Lease renewal", renamed)
    }
}
