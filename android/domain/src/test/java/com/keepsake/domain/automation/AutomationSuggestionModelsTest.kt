package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AutomationSuggestionModelsTest {
    private val evidence = SuggestionEvidence("d1", "f1", "expiration_date", "2026-05-01", confirmed = true, uncertain = false)

    @Test
    fun `suggestion models keep evidence and validate identity`() {
        val suggestion = AutomationSuggestion(
            id = "s1", accountId = "acct-a", template = AutomationTemplate.INSURANCE_EXPIRATION,
            documentId = evidence.documentId, fieldId = evidence.fieldId, fieldName = evidence.fieldName,
            value = evidence.value, evidenceSummary = "policy field", uncertain = false,
            dedupeKey = "k1", createdAt = 1_000L,
        )
        assertEquals(SuggestionStatus.PENDING, suggestion.status)
        assertEquals(null, suggestion.decidedAt)
        assertThrows(IllegalArgumentException::class.java) { suggestion.copy(accountId = "") }
        assertThrows(IllegalArgumentException::class.java) { suggestion.copy(dedupeKey = " ") }
    }
}
