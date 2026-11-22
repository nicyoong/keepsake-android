package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DocumentIntelligenceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an unanalyzed document offers analysis`() {
        var analyzed = false
        compose.setContent {
            KeepsakeTheme {
                DocumentIntelligenceSection(
                    intelligence = null,
                    isAnalyzing = false,
                    onAnalyze = { analyzed = true },
                    onReview = { _, _, _ -> },
                    onCorrectCategory = {},
                )
            }
        }
        compose.onNodeWithText("No analysis yet. Run the local analysis after text extraction.")
            .assertExists()
        compose.onNodeWithText("Analyze").performClick()
        assertTrue(analyzed)
    }
}
