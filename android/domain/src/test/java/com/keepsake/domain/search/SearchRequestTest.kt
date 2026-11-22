package com.keepsake.domain.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchRequestTest {

    private val query = SearchQueryParser.parse("acme") as ParsedSearchQuery.Valid

    @Test
    fun `a request keeps its parsed query and filters`() {
        val request = SearchRequest(query, SearchFilter(tagId = "t1"), limit = 10)

        assertEquals("\"acme\"", request.query.expression)
        assertEquals("t1", request.filter.tagId)
        assertEquals(10, request.limit)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a page size above the maximum is rejected`() {
        SearchRequest(query, limit = SearchRequest.MAX_LIMIT + 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a page size below one is rejected`() {
        SearchRequest(query, limit = 0)
    }
}
