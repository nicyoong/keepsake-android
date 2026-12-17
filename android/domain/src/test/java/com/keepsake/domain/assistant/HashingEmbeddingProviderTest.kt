package com.keepsake.domain.assistant

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HashingEmbeddingProviderTest {
    @Test
    fun `embeddings are deterministic and normalized`() = runTest {
        val provider = HashingEmbeddingProvider()
        val first = provider.embed(listOf("vehicle insurance policy")).single()
        val second = provider.embed(listOf("vehicle insurance policy")).single()
        assertEquals(provider.dimensions, first.size)
        assertTrue(first.contentEquals(second))
        val norm = kotlin.math.sqrt(first.sumOf { (it * it).toDouble() })
        assertEquals(1.0, norm, 0.0001)
        val other = provider.embed(listOf("grocery receipt total")).single()
        assertTrue(provider.similarity(first, second) > provider.similarity(first, other))
    }

    @Test
    fun `model version changes require reindex and chunks are bounded`() {
        assertFalse(EmbeddingVersions.needsReindex(HashingEmbeddingProvider.CURRENT_MODEL_ID, HashingEmbeddingProvider.CURRENT_MODEL_ID))
        assertTrue(EmbeddingVersions.needsReindex("old-model", HashingEmbeddingProvider.CURRENT_MODEL_ID))
        assertTrue(EmbeddingVersions.needsReindex(null, HashingEmbeddingProvider.CURRENT_MODEL_ID))
        val chunks = EmbeddingVersions.chunkText("a".repeat(1700), maxChars = 800)
        assertEquals(3, chunks.size)
        assertTrue(chunks.all { it.length <= 800 })
    }
}
