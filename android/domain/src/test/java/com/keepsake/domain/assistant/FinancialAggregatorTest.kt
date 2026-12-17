package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialAggregatorTest {
    private fun amount(id: String, doc: String, value: String, currency: String, date: LocalDate? = null) = EvidenceItem(
        id = id, documentId = doc, documentVersion = 1, documentTitle = "Doc $doc", kind = EvidenceKind.FIELD, snippet = "Total $value",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, fieldName = "total_amount", fieldId = "f-$id", value = value, currency = currency, documentDate = date)
    @Test
    fun `decimals stay exact and duplicate rows are counted once`() {
        val result = FinancialAggregator().aggregate(listOf(amount("a", "d1", "0.10", "MYR"), amount("b", "d1", "0.20", "MYR"), amount("a", "d1", "0.10", "MYR")))
        assertEquals(BigDecimal("0.30"), result.totals.single().total)
        assertEquals(2, result.totals.single().count)
    }
    @Test
    fun `currencies stay separate and date and amount filters apply`() {
        val year = DateBound(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))
        val items = listOf(amount("a", "d1", "100.00", "MYR", LocalDate.of(2025, 5, 1)), amount("b", "d2", "50.00", "MYR", LocalDate.of(2026, 2, 1)), amount("c", "d3", "20.00", "USD", LocalDate.of(2026, 3, 1)))
        val result = FinancialAggregator().aggregate(items, year)
        assertEquals(2, result.totals.size)
        assertTrue(result.hasMultipleCurrencies)
        assertEquals(BigDecimal("50.00"), result.totals.first { it.currency == "MYR" }.total)
        assertTrue(result.excluded.contains("a"))
        val filter = AmountFilter(AmountOperator.AT_LEAST, BigDecimal("150.00"), "MYR")
        val filtered = FinancialAggregator().aggregate(listOf(amount("x", "d4", "200.00", "MYR"), amount("y", "d5", "100.00", "MYR")), amount = filter)
        assertEquals(BigDecimal("200.00"), filtered.totals.single().total)
    }
}
