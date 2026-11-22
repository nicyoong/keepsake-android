package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.EntityKind
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.RecognizedEntity
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IntelligenceFactsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `dates and entities are listed`() {
        val result = DocumentIntelligence(
            "d1", DocumentCategory.INVOICE, Confidence.HIGH, ExtractionMethod.RULE,
            events = listOf(
                ExtractedEvent(
                    "d1:event:payment_due:2026-01-31", EventType.PAYMENT_DUE,
                    LocalDate.of(2026, 1, 31), title = "Payment due", confidence = Confidence.HIGH,
                ),
            ),
            entities = listOf(
                RecognizedEntity(EntityKind.ORG, "Acme Berhad", "acme berhad", confidence = Confidence.HIGH),
            ),
            extractorVersion = "intelligence-1", extractionVersion = 1, updatedAt = 1L,
        )
        compose.setContent { KeepsakeTheme { IntelligenceFacts(result) } }
        compose.onNodeWithText("Payment due: 2026-01-31 (HIGH)").assertExists()
        compose.onNodeWithText("Acme Berhad (ORG, HIGH)").assertExists()
    }
}
