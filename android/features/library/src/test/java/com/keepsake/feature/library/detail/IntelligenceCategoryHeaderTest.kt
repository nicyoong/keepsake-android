package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractionMethod
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IntelligenceCategoryHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the category is shown and can be corrected`() {
        var corrected: DocumentCategory? = null
        val result = DocumentIntelligence(
            "d1", DocumentCategory.INVOICE, Confidence.HIGH, ExtractionMethod.RULE,
            extractorVersion = "intelligence-1", extractionVersion = 1, updatedAt = 1L,
        )
        compose.setContent {
            KeepsakeTheme {
                IntelligenceCategoryHeader(result) { corrected = it }
            }
        }
        compose.onNodeWithText("Invoice").assertExists()
        compose.onNodeWithText("Change category").performClick()
        compose.onNodeWithText("Receipt").performClick()
        assertEquals(DocumentCategory.RECEIPT, corrected)
    }
}
