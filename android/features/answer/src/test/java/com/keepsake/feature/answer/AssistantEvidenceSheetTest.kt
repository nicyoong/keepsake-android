package com.keepsake.feature.answer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.assistant.CitationRef
import com.keepsake.domain.assistant.EvidenceSourceType
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantEvidenceSheetTest {
    @get:Rule val compose = createComposeRule()
    @Test
    fun `evidence sheet shows snippet, verification and opens the document`() {
        val citation = CitationRef("cit1", "d1", 2, "Renewal date is 1 May 2026", EvidenceSourceType.USER_CONFIRMED, true, pageNumber = 3, documentTitle = "Policy A")
        var opened = false
        compose.setContent { KeepsakeTheme { AssistantEvidenceSheet(citation, onDismiss = {}, onOpenDocument = { opened = true }) } }
        compose.onNodeWithText("Policy A").assertIsDisplayed()
        compose.onNodeWithText("Page 3").assertIsDisplayed()
        compose.onNodeWithText("\"Renewal date is 1 May 2026\"").assertIsDisplayed()
        compose.onNodeWithText("Verified against stored source").assertIsDisplayed()
        compose.onNodeWithText("Open document").performClick()
        assertTrue(opened)
    }
}
