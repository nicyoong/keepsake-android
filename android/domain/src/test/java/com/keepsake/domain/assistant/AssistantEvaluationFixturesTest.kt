package com.keepsake.domain.assistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantEvaluationFixturesTest {
    @Test
    fun `evaluation corpus has unique evidence ids and covers lookup, conflict and exclusion`() {
        val ids = AssistantEvaluationFixtures.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(AssistantEvaluationFixtures.all.all { it.verified && it.pageNumber != null })
        assertTrue(AssistantEvaluationFixtures.cases.any { it.expectsConflict })
        assertTrue(AssistantEvaluationFixtures.cases.any { it.excludedDocumentIds.isNotEmpty() && it.requiredEvidenceIds.isNotEmpty() })
        assertTrue(AssistantEvaluationFixtures.cases.all { it.question.isNotBlank() })
    }
}
