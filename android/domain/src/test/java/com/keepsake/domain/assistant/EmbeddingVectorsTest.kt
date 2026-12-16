package com.keepsake.domain.assistant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class EmbeddingVectorsTest {
    @Test
    fun `vectors round trip and malformed values decode to null`() = runTest {
        val vector = HashingEmbeddingProvider().embed(listOf("vehicle insurance policy")).single()
        val decoded = EmbeddingVectors.decode(EmbeddingVectors.encode(vector))
        assertEquals(vector.size, decoded?.size)
        assertTrue(vector.contentEquals(decoded))
        assertEquals(1.0, EmbeddingVectors.cosine(vector, decoded!!), 0.0001)
        assertNull(EmbeddingVectors.decode("[]"))
        assertNull(EmbeddingVectors.decode("[1.0,not-a-number]"))
    }
}
