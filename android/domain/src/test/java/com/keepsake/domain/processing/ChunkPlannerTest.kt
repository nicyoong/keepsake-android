package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkPlannerTest {

    private val document = ExtractedDocument(
        listOf(
            PageText(1, "first page text", TextSource.EMBEDDED),
            PageText(2, "second page text", TextSource.OCR),
        ),
    )

    @Test
    fun `chunks are numbered across pages and keep their page`() {
        val chunks = ChunkPlanner(TextChunker(ChunkConfig(20, 4, 5))).plan("d1", document, 7L)

        assertEquals(chunks.indices.toList(), chunks.map { it.seq })
        assertEquals(listOf("d1:c0", "d1:c1"), chunks.map { it.id })
        assertEquals(listOf(1, 2), chunks.map { it.page })
        assertEquals("first page text", chunks[0].text)
        assertEquals(0, chunks[0].charStart)
        assertEquals(15, chunks[0].charEnd)
        assertEquals(7L, chunks[0].createdAt)
        assertEquals("d1", chunks[0].documentId)
    }

    @Test
    fun `planning the same document twice gives the same chunks`() {
        val planner = ChunkPlanner(TextChunker(ChunkConfig(20, 4, 5)))
        assertEquals(planner.plan("d1", document, 7L), planner.plan("d1", document, 7L))
    }

    @Test
    fun `an empty document produces no chunks`() {
        assertEquals(emptyList<Any>(), ChunkPlanner().plan("d1", ExtractedDocument.Empty, 7L))
    }

    @Test
    fun `the chunk limit bounds the stored output`() {
        val longPage = ExtractedDocument(listOf(PageText(1, "word ".repeat(50), TextSource.EMBEDDED)))
        val chunks = ChunkPlanner(TextChunker(ChunkConfig(20, 4, 5)), maxChunks = 2)
            .plan("d1", longPage, 7L)
        assertEquals(2, chunks.size)
        assertTrue(chunks.all { it.seq < 2 })
    }
}
