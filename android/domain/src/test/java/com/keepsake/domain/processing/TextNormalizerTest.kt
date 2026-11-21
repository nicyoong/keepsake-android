package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun `line endings and inner whitespace are repaired`() {
        assertEquals(
            "first line\nsecond line",
            TextNormalizer.normalize("first   line\r\nsecond\tline\r\n"),
        )
    }

    @Test
    fun `at most one blank line survives between paragraphs`() {
        assertEquals(
            "one\n\ntwo",
            TextNormalizer.normalize("\n\none\n\n\n\n   \ntwo\n\n"),
        )
        assertEquals("", TextNormalizer.normalize("   \n\t\n"))
    }

    @Test
    fun `unicode spaces and invisible characters are removed`() {
        assertEquals(
            "Total 1 200 EUR",
            TextNormalizer.normalize("Total\u00A01\u202F200\u00A0EUR\u200B"),
        )
        assertEquals("zerowidth", TextNormalizer.normalize("zero\u0007width"))
        assertEquals("plain", TextNormalizer.normalize("plain\u00AD"))
    }

    @Test
    fun `unicode letters and punctuation are preserved`() {
        val text = "Café, naïve, résumé. 東京. чисел. \uD83D\uDCC4"
        assertEquals(text, TextNormalizer.normalize(text))
    }

    @Test
    fun `empty input stays empty`() {
        assertEquals("", TextNormalizer.normalize(""))
    }
}
