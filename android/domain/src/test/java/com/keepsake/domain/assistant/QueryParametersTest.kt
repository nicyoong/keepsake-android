package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryParametersTest {
    @Test
    fun `query parameters accept the extraction field vocabulary`() {
        val params = QueryParameters(
            categories = setOf(DocumentCategory.INSURANCE),
            fieldNames = setOf("expiration_date"),
            limit = 5,
        )
        assertEquals(5, params.limit)
        assertEquals(setOf("expiration_date"), params.fieldNames)
    }

    @Test
    fun `unknown field names and out of range limits are rejected`() {
        assertTrue(runCatching { QueryParameters(fieldNames = setOf("1=1; DROP TABLE")) }.isFailure)
        assertTrue(runCatching { QueryParameters(fieldNames = setOf("total; DELETE")) }.isFailure)
        assertTrue(runCatching { QueryParameters(limit = 0) }.isFailure)
        assertTrue(runCatching { QueryParameters(limit = 21) }.isFailure)
    }

    @Test
    fun `entity text and document ids are bounded`() {
        assertTrue(runCatching { QueryParameters(entityName = "x".repeat(121)) }.isFailure)
        assertTrue(runCatching { QueryParameters(searchText = "x".repeat(201)) }.isFailure)
        assertTrue(runCatching { QueryParameters(documentIds = listOf("")) }.isFailure)
    }
}
