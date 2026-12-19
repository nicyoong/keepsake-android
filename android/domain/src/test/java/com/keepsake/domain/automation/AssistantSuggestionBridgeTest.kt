package com.keepsake.domain.automation

import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.EvidenceKind
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.assistant.RetrievalStrategy
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantSuggestionBridgeTest {
    @Test
    fun `assistant evidence produces suggestions with uncertain values marked`() {
        val item = EvidenceItem(
            id = "ev1", documentId = "d1", documentVersion = 1, documentTitle = "Policy",
            kind = EvidenceKind.FIELD, snippet = "Expires on 2026-05-01",
            sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH,
            verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0,
            fieldName = "expiration_date", fieldId = "f1", value = "2026-05-01",
            normalizedValue = "2026-05-01", date = LocalDate.of(2026, 5, 1),
            category = DocumentCategory.INSURANCE,
        )
        val suggestion = AssistantSuggestionBridge.suggestionsFromEvidence("acct-a", listOf(item), emptyList(), 1_000L).single()
        assertTrue(suggestion.uncertain)
        assertEquals("f1", suggestion.fieldId)
        assertTrue(suggestion.dedupeKey.contains("2026-05-01"))
    }
}
