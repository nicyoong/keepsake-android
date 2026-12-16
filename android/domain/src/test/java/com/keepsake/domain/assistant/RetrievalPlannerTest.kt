package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetrievalPlannerTest {
    private val planner = RetrievalPlanner()

    private fun plan(question: String): RetrievalPlan {
        val query = (QueryUnderstanding().understand(question) as UnderstandingResult.Ready).query
        return planner.plan(query)
    }

    @Test
    fun `field and timeline questions prioritize structured evidence`() {
        val field = plan("When does my insurance expire?")
        assertTrue(field.strategies.contains(RetrievalStrategy.STRUCTURED_FIELDS))
        assertTrue(field.strategies.contains(RetrievalStrategy.TIMELINE))
        assertTrue(plan("What is my policy number?").strategies.first() == RetrievalStrategy.STRUCTURED_FIELDS)
        assertEquals(listOf(RetrievalStrategy.STRUCTURED_FIELDS), plan("How much did I spend last year?").strategies)
    }

    @Test
    fun `clause and search questions combine text evidence`() {
        val clause = plan("What does the termination clause say?")
        assertTrue(clause.strategies.containsAll(listOf(RetrievalStrategy.KEYWORD_SEARCH, RetrievalStrategy.SEMANTIC_SEARCH)))
        val search = plan("Find my latest vehicle invoice")
        assertTrue(search.strategies.contains(RetrievalStrategy.KEYWORD_SEARCH))
        assertTrue(search.strategies.contains(RetrievalStrategy.SEMANTIC_SEARCH))
    }

    @Test
    fun `general questions build no personal retrieval plan`() {
        assertTrue(plan("What is a deductible?").strategies.isEmpty())
        assertFalse(plan("Compare two insurance policies").strategies.isEmpty())
    }
}
