package com.keepsake.domain.automation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationSuggestionEngineTest {
    private val evidence = SuggestionEvidence(
        documentId = "d1", fieldId = "f1", fieldName = "expiration_date",
        value = "2026-05-01", confirmed = true, uncertain = false, sourceType = "USER_CONFIRMED",
    )

    @Test
    fun `a confirmed field produces one evidence backed suggestion`() {
        val suggestion = AutomationSuggestionEngine.suggest(
            "acct-a", "d1", "INSURANCE", listOf(evidence), emptyList(), 1_000L,
        ).single()
        assertEquals(AutomationTemplate.INSURANCE_EXPIRATION, suggestion.template)
        assertFalse(suggestion.uncertain)
        assertTrue(suggestion.evidenceSummary.contains("d1"))
        assertTrue(suggestion.evidenceSummary.contains("2026-05-01"))
        val rule = AutomationSuggestionEngine.approve(suggestion, "acct-a", "r-new", 1_000L)
        assertTrue(rule.enabled)
        assertEquals("r-new", rule.id)
    }

    @Test
    fun `uncertain values need confirmation and dismissed suggestions stay suppressed`() {
        val uncertain = evidence.copy(confirmed = false, uncertain = true)
        val first = AutomationSuggestionEngine.suggest("acct-a", "d1", "INSURANCE", listOf(uncertain), emptyList(), 1_000L).single()
        assertTrue(first.uncertain)
        assertFalse(AutomationSuggestionEngine.approve(first, "acct-a", "r-new", 1_000L).enabled)
        val dismissed = AutomationSuggestionEngine.dismiss(first, "acct-a", 1_001L)
        assertTrue(AutomationSuggestionEngine.suggest("acct-a", "d1", "INSURANCE", listOf(uncertain), listOf(dismissed), 1_002L).isEmpty())
        assertThrows(IllegalArgumentException::class.java) { AutomationSuggestionEngine.dismiss(first, "acct-b", 1_000L) }
    }
}
