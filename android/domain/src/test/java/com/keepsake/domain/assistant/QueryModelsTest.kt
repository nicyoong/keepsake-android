package com.keepsake.domain.assistant

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryModelsTest {
    @Test
    fun `a date bound contains its endpoints and rejects a reversed range`() {
        val bound = DateBound(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))
        assertTrue(bound.contains(LocalDate.of(2026, 6, 1)))
        assertFalse(bound.contains(LocalDate.of(2025, 12, 31)))
        assertEquals("date range must be ordered", runCatching {
            DateBound(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1))
        }.exceptionOrNull()?.message)
    }

    @Test
    fun `amount keeps its decimal value and currency format`() {
        val filter = AmountFilter(AmountOperator.AT_LEAST, BigDecimal("100.50"), "MYR")
        assertEquals(BigDecimal("100.50"), filter.amount)
        assertTrue(runCatching { AmountFilter(AmountOperator.EQUAL, BigDecimal.ONE, "rm") }.isFailure)
        assertTrue(runCatching { AmountFilter(AmountOperator.EQUAL, BigDecimal("-1")) }.isFailure)
    }

    @Test
    fun `an interpreted query requires a question for clarification`() {
        val query = InterpretedQuery("when?", "when", AssistantIntent.TIMELINE_QUERY)
        assertFalse(query.requiresClarification)
        assertTrue(runCatching {
            query.copy(requiresClarification = true, clarificationQuestion = null)
        }.isFailure)
    }
}
