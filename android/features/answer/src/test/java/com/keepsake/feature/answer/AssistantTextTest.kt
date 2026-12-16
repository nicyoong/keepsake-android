package com.keepsake.feature.answer
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test
class AssistantTextTest {
    @Test
    fun `bold markers become styled spans and plain text is preserved`() {
        val result = assistantMarkdown("Renewal is **1 May 2026** for Policy A.")
        assertEquals("Renewal is 1 May 2026 for Policy A.", result.text)
        val bold = result.spanStyles.single()
        assertEquals(11, bold.start)
        assertEquals(21, bold.end)
        assertEquals(FontWeight.SemiBold, bold.item.fontWeight)
    }
    @Test
    fun `unclosed bold marker stays visible`() {
        assertEquals("Cost **unknown", assistantMarkdown("Cost **unknown").text)
        assertEquals("", assistantMarkdown("").text)
    }
}
