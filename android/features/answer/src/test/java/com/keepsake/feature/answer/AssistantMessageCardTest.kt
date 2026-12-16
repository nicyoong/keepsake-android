package com.keepsake.feature.answer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.assistant.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantMessageCardTest {
    @get:Rule val compose = createComposeRule()
    private val citation = CitationRef("cit1", "d1", 1, "Renews 1 May 2026", EvidenceSourceType.USER_CONFIRMED, true, pageNumber = 2, documentTitle = "Policy A")
    private fun message(answer: AssistantAnswer) = AssistantMessage("a1", "c1", MessageRole.ASSISTANT, answer.text, MessageStatus.COMPLETE, 1L, answer = answer)
    @Test
    fun `answer shows provisional warning, citation chips, suggestions and feedback`() {
        var opened: CitationRef? = null
        var suggested: String? = null
        var rating: FeedbackRating? = null
        val answer = AssistantAnswer(
            "Your policy renews on **1 May 2026** [1].",
            AnswerStatus.CONTRADICTORY,
            AnswerConfidence.MEDIUM,
            citations = listOf(citation),
            followUpSuggestions = listOf("When is the next payment?"),
            isProvisional = true,
        )
        compose.setContent {
            KeepsakeTheme { AssistantMessageCard(message(answer), { opened = it }, { suggested = it }, { _, r -> rating = r }) }
        }
        compose.onNodeWithText("Provisional answer. Evidence validation is still running.").assertIsDisplayed()
        compose.onNodeWithText("Sources conflict on this point. Review the citations before acting.").assertIsDisplayed()
        compose.onNodeWithText("1 Policy A p.2").performClick(); compose.onNodeWithText("When is the next payment?").performClick(); compose.onNodeWithText("Helpful").performClick()
        assertEquals(citation, opened)
        assertEquals("When is the next payment?", suggested)
        assertEquals(FeedbackRating.HELPFUL, rating)
    }
}
