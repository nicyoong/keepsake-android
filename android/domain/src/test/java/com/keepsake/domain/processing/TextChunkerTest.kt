package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextChunkerTest {

    private val config = ChunkConfig(targetSize = 40, overlap = 8, minSize = 10)

    @Test
    fun `offsets select the chunk text exactly and order is stable`() {
        val text = "First paragraph of the lease.\n\nSecond paragraph follows here."
        val chunks = TextChunker(config).chunk(1, text)

        assertTrue(chunks.isNotEmpty())
        chunks.forEach { chunk ->
            assertEquals(chunk.text, text.substring(chunk.startOffset, chunk.endOffset))
            assertEquals(1, chunk.pageNumber)
        }
        assertEquals(chunks.indices.toList(), chunks.map { it.index })
    }

    @Test
    fun `the same text and config always produce the same chunks`() {
        val text = "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu"
        assertEquals(
            TextChunker(config).chunk(2, text),
            TextChunker(config).chunk(2, text),
        )
    }

    @Test
    fun `a paragraph break is preferred over a hard cut`() {
        val text = "Short first part.\n\nThis second paragraph is long enough to matter."
        assertEquals("Short first part.", TextChunker(config).chunk(1, text).first().text)
    }

    @Test
    fun `long paragraphs split without cutting words and chunks overlap`() {
        val text = "keepsake ".repeat(20).trim()
        val chunks = TextChunker(config).chunk(1, text)

        assertTrue(chunks.size > 2)
        chunks.forEach { assertTrue(it.text.length <= config.targetSize) }
        assertTrue((1 until chunks.size).any { chunks[it].startOffset < chunks[it - 1].endOffset })
        assertTrue(chunks.all { it.text.split(" ").all { word -> word == "keepsake" } })
    }

    @Test
    fun `empty and blank pages produce no chunks`() {
        assertEquals(emptyList<TextChunkDraft>(), TextChunker(config).chunk(1, ""))
        assertEquals(emptyList<TextChunkDraft>(), TextChunker(config).chunk(1, "   \n\n "))
    }
}
