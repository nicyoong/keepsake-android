package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextIndexTest {

    private fun chunk(id: String, page: Int, text: String) =
        Chunk(id, "d1", page, page, null, text, 0, text.length, null, 1L)

    @Test
    fun `a label resolves to its line and exact value offsets`() {
        val index = TextIndex.of(listOf(chunk("d1:c0", 1, "INVOICE\nInvoice No: INV-7")))
        val found = index.labeled("Invoice No")!!

        assertEquals("INV-7", found.value)
        assertEquals(1, found.line.pageNumber)
        assertEquals("d1:c0", found.line.chunkId)
        assertEquals("Invoice No: INV-7", found.evidence.quote)
        assertEquals(8, found.evidence.start)
    }

    @Test
    fun `labels are case insensitive and allow a hash separator`() {
        val index = TextIndex.of(listOf(chunk("d1:c0", 1, "invoice # A-9")))
        assertEquals("A-9", index.labeled("Invoice")?.value)
    }

    @Test
    fun `a missing label returns null instead of an offset`() {
        val index = TextIndex.of(listOf(chunk("d1:c0", 1, "Total: 10.00")))
        assertNull(index.labeled("Policy Number"))
    }

    @Test
    fun `the first meaningful line skips blank chunks`() {
        val index = TextIndex.of(listOf(chunk("d1:c0", 1, "\n"), chunk("d1:c1", 2, "Receipt")))
        assertEquals("Receipt", index.firstMeaningfulLine()?.text)
    }
}
