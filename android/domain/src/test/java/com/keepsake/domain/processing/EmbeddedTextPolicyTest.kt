package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedTextPolicyTest {

    @Test
    fun `a page with a real paragraph keeps its embedded text`() {
        val text = "The tenant shall pay the rent on the first day of each month."
        assertFalse(EmbeddedTextPolicy.needsOcr(text))
    }

    @Test
    fun `a page number or stamp alone needs ocr`() {
        assertTrue(EmbeddedTextPolicy.needsOcr("12"))
        assertTrue(EmbeddedTextPolicy.needsOcr("Confidential"))
        assertTrue(EmbeddedTextPolicy.needsOcr(""))
    }

    @Test
    fun `punctuation and whitespace do not count as text`() {
        assertEquals(3, EmbeddedTextPolicy.meaningfulCharacters(" a . , \n b c "))
        assertTrue(EmbeddedTextPolicy.needsOcr("- - - - - - - - - - - - - - - - - - - - - - - -"))
    }

    @Test
    fun `the threshold is counted in letters and digits`() {
        val justBelow = "a".repeat(EmbeddedTextPolicy.MIN_TEXT_CHARACTERS - 1)
        val atThreshold = "a".repeat(EmbeddedTextPolicy.MIN_TEXT_CHARACTERS)
        assertTrue(EmbeddedTextPolicy.needsOcr(justBelow))
        assertFalse(EmbeddedTextPolicy.needsOcr(atThreshold))
    }
}
