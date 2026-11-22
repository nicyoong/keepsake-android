package com.keepsake.feature.library.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMatchTest {
    @Test
    fun `matches every occurrence case insensitively`() {
        assertEquals(
            listOf(4..7, 19..22),
            matchRanges("The ACME lease, an acme deal", "acme"),
        )
    }

    @Test
    fun `a blank phrase never highlights`() {
        assertTrue(matchRanges("Some text", "").isEmpty())
        assertTrue(matchRanges("Some text", null).isEmpty())
        assertTrue(matchRanges("Some text", "   ").isEmpty())
    }

    @Test
    fun `a phrase absent from the page yields no range`() {
        assertTrue(matchRanges("Some text", "invoice").isEmpty())
    }

    @Test
    fun `ranges do not overlap for a repeated short phrase`() {
        assertEquals(listOf(0..1, 2..3), matchRanges("aaaa", "aa"))
    }

    @Test
    fun `a match keeps unicode offsets correct`() {
        val text = "Café Résumé café"
        assertEquals(listOf(0..3, 12..15), matchRanges(text, "café"))
    }

    @Test
    fun `focus without a page applies to every page`() {
        assertTrue(SearchFocus(phrase = "x").appliesTo(3))
        assertFalse(SearchFocus(page = 3, phrase = "x").appliesTo(4))
        assertTrue(SearchFocus(page = 3, phrase = "x").appliesTo(3))
    }
}
