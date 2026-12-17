package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryParameterExtractorTest {
    private val extractor = QueryParameterExtractor { LocalDate.of(2026, 6, 15) }

    @Test
    fun `document search and aggregation extract typed parameters`() {
        val search = extractor.extract("find my latest vehicle invoice", AssistantIntent.DOCUMENT_SEARCH)
        assertEquals(setOf(DocumentCategory.INVOICE), search.categories)
        assertEquals("vehicle", search.searchText)
        assertTrue(search.latestOnly)
        val spend = extractor.extract("how much did i spend on maintenance last year", AssistantIntent.AGGREGATION)
        assertEquals(LocalDate.of(2025, 1, 1), spend.dateRange?.from)
        assertTrue(spend.fieldNames.contains("total_amount"))
    }

    @Test
    fun `amount filters keep exact decimals and entity phrases are cleaned`() {
        val amount = extractor.extract("find invoices over rm 1,250.50", AssistantIntent.DOCUMENT_SEARCH)
        assertEquals(AmountOperator.AT_LEAST, amount.amount?.operator)
        assertEquals(BigDecimal("1250.50"), amount.amount?.amount)
        assertEquals("MYR", amount.amount?.currency)
        assertNull(extractor.extract("find invoices", AssistantIntent.DOCUMENT_SEARCH).amount)
        val entity = extractor.extract("show documents related to my previous employer", AssistantIntent.MULTI_DOCUMENT_REASONING)
        assertEquals("previous employer", entity.entityName)
    }
}
