package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Test

class ChunkModelsTest {

    @Test
    fun `the default config is page sized with a partial overlap`() {
        val config = ChunkConfig()
        assertEquals(800, config.targetSize)
        assertEquals(120, config.overlap)
        assertEquals(48, config.minSize)
    }

    @Test
    fun `a draft carries its page, order and exact span`() {
        val draft = TextChunkDraft(3, 7, "rent", 12, 16)
        assertEquals(3, draft.pageNumber)
        assertEquals(7, draft.index)
        assertEquals(16 - 12, draft.text.length)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `overlap must be smaller than the target size`() {
        ChunkConfig(targetSize = 10, overlap = 10)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `the minimum size must fit inside the target`() {
        ChunkConfig(targetSize = 10, overlap = 2, minSize = 11)
    }
}
