package com.keepsake.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryParserTest {

    private fun valid(query: String): ParsedSearchQuery.Valid =
        SearchQueryParser.parse(query) as ParsedSearchQuery.Valid

    @Test
    fun `a single word becomes one quoted term`() {
        assertEquals("\"invoice\"", valid("invoice").expression)
    }

    @Test
    fun `multiple words are combined with and`() {
        assertEquals("\"acme\" AND \"invoice\"", valid("acme  invoice").expression)
    }

    @Test
    fun `a quoted phrase stays a phrase`() {
        val query = valid("\"acme corp\"")
        assertEquals("\"acme corp\"", query.expression)
        assertEquals(listOf("acme corp"), query.phrases)
    }

    @Test
    fun `a trailing star becomes a prefix query`() {
        assertEquals("\"invo\"*", valid("invo*").expression)
        assertEquals("\"acme corp\"*", valid("\"acme corp\"*").expression)
    }

    @Test
    fun `a leading minus excludes a term`() {
        assertEquals("(\"acme\") NOT (\"draft\")", valid("acme -draft").expression)
        assertEquals(listOf("draft"), valid("acme -draft").exclusions)
    }

    @Test
    fun `several exclusions are subtracted together`() {
        assertEquals("(\"acme\") NOT (\"draft\" OR \"copy\")", valid("acme -draft -copy").expression)
    }

    @Test
    fun `punctuation stays inside a quoted literal`() {
        assertEquals("\"acme-corp\"", valid("acme-corp").expression)
        assertEquals("\"INV/2026/04\"", valid("INV/2026/04").expression)
        assertEquals("\"a.b\"", valid("a.b").expression)
    }

    @Test
    fun `unicode letters are preserved`() {
        assertEquals("\"Müller\"", valid("Müller").expression)
        assertEquals("\"東京\"", valid("東京").expression)
    }

    @Test
    fun `ftsc operators typed by a user stay literal`() {
        assertEquals("\"acme\" AND \"OR\" AND \"NEAR\"", valid("acme OR NEAR").expression)
        assertEquals("\"(acme\"", valid("(acme").expression)
    }

    @Test
    fun `an empty query is empty rather than invalid`() {
        assertEquals(ParsedSearchQuery.Empty, SearchQueryParser.parse("   "))
    }

    @Test
    fun `punctuation without letters is an empty query`() {
        assertEquals(ParsedSearchQuery.Empty, SearchQueryParser.parse("... ---"))
        assertEquals(ParsedSearchQuery.Empty, SearchQueryParser.parse("\"\""))
    }

    @Test
    fun `an unclosed quote is invalid`() {
        val result = SearchQueryParser.parse("\"acme corp")
        assertEquals(
            ParsedSearchQuery.Invalid(SearchTokenizer.UNCLOSED_QUOTE),
            result,
        )
    }

    @Test
    fun `only exclusions is invalid`() {
        val result = SearchQueryParser.parse("-draft -copy")
        assertTrue(result is ParsedSearchQuery.Invalid)
    }

    @Test
    fun `a very long query is rejected`() {
        val result = SearchQueryParser.parse("a".repeat(SearchQueryParser.MAX_INPUT_LENGTH + 1))
        assertEquals(ParsedSearchQuery.Invalid(SearchQueryParser.TOO_LONG), result)
    }

    @Test
    fun `too many tokens is rejected instead of silently truncated`() {
        val query = (1..SearchTokenizer.MAX_TOKENS + 1).joinToString(" ") { "word$it" }
        assertEquals(ParsedSearchQuery.Invalid(SearchTokenizer.TOO_MANY), SearchQueryParser.parse(query))
    }
}
