package com.keepsake.feature.answer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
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
class AssistantScreenTest {
    @get:Rule val compose = createComposeRule()
    @Test
    fun `screen shows offline notice, citations, evidence and sends a question`() {
        var opened: CitationRef? = null; var documentOpened = false; var sent = false
        val citation = CitationRef("cit1", "d1", 1, "Renews 1 May 2026", EvidenceSourceType.MACHINE_EXTRACTED, true, pageNumber = 2, documentTitle = "Policy A")
        val answer = AssistantAnswer("Your policy renews on 1 May 2026 [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH, citations = listOf(citation))
        val message = AssistantMessage("a1", "c1", MessageRole.ASSISTANT, answer.text, MessageStatus.COMPLETE, 1L, answer = answer)
        val state = mutableStateOf(AssistantUiState(messages = listOf(message), input = "When?"))
        compose.setContent { KeepsakeTheme { AssistantScreen(state.value, isOnline = false, onSend = { sent = true }, onCitation = { opened = it }, onDismissCitation = { state.value = state.value.copy(selectedCitation = null) }, onOpenDocument = { documentOpened = true; state.value = state.value.copy(selectedCitation = null) }) } }
        compose.onNodeWithText("You are offline. Saved conversations are available. New cloud-backed retrieval may be unavailable.").assertIsDisplayed(); compose.onNodeWithText("Ask about your documents").assertDoesNotExist(); compose.onNodeWithText("1 Policy A p.2").performClick()
        assertEquals(citation, opened); compose.onNodeWithText("Send").performClick(); assertEquals(true, sent)
        state.value = state.value.copy(selectedCitation = citation)
        compose.onNodeWithText("Evidence").assertIsDisplayed(); compose.onNodeWithText("Open document").performSemanticsAction(SemanticsActions.OnClick); compose.waitForIdle()
        assertEquals(true, documentOpened)
    }
}
