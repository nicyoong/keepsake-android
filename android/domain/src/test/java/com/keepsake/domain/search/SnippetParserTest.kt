package com.keepsake.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnippetParserTest {

    @Test
    fun `markers become highlight segments in order`() {
        val snippet = SnippetParser.parse("Pay ${SnippetParser.OPEN}Acme${SnippetParser.CLOSE} today")

        assertEquals("Pay Acme today", snippet.plainText)
        assertEquals(
            listOf(
                SnippetSegment("Pay ", false),
                SnippetSegment("Acme", true),
                SnippetSegment(" today", false),
            ),
            snippet.segments,
        )
    }

    @Test
    fun `an empty or null snippet has no segments`() {
        assertEquals(SearchSnippet.Empty, SnippetParser.parse(null))
        assertEquals(SearchSnippet.Empty, SnippetParser.parse(""))
    }

    @Test
    fun `a snippet without markers is one plain segment`() {
        val snippet = SnippetParser.parse("acme invoice")

        assertEquals(listOf(SnippetSegment("acme invoice", false)), snippet.segments)
        assertFalse(snippet.hasHighlight)
    }

    @Test
    fun `an unbalanced marker never loses the following text`() {
        val snippet = SnippetParser.parse("Pay ${SnippetParser.OPEN}Acme")

        assertEquals("Pay Acme", snippet.plainText)
        assertTrue(snippet.hasHighlight)
    }

    @Test
    fun `a phrase match highlights every word and keeps ellipses`() {
        val snippet = SnippetParser.parse(
            "... ${SnippetParser.OPEN}acme corp${SnippetParser.CLOSE} invoice ...",
        )

        assertTrue(snippet.hasHighlight)
        assertTrue(snippet.plainText.startsWith("... "))
        assertTrue(snippet.plainText.endsWith(" ..."))
    }
}
