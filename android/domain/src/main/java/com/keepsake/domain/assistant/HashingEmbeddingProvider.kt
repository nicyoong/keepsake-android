package com.keepsake.domain.assistant

import kotlin.math.sqrt

/** Deterministic local baseline embedder. It is not a trained model and makes no accuracy claim. */
class HashingEmbeddingProvider(
    override val modelId: String = CURRENT_MODEL_ID,
    override val dimensions: Int = 64,
) : AiEmbeddingProvider {
    init {
        require(modelId.isNotBlank() && dimensions in 8..1024) { "embedding configuration is invalid" }
    }

    override suspend fun embed(texts: List<String>): List<FloatArray> = texts.map(::embedOne)

    private fun embedOne(text: String): FloatArray {
        val vector = FloatArray(dimensions)
        val tokens = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        for (token in tokens) {
            val hash = token.hashCode()
            val index = Math.floorMod(hash, dimensions)
            vector[index] += if (hash and 1 == 0) 1f else -1f
        }
        val norm = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat()
        return if (norm > 0f) FloatArray(dimensions) { vector[it] / norm } else vector
    }

    fun similarity(a: FloatArray, b: FloatArray): Double {
        require(a.size == b.size) { "vectors must have the same dimensions" }
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        return if (normA == 0.0 || normB == 0.0) 0.0 else dot / (sqrt(normA) * sqrt(normB))
    }

    companion object {
        const val CURRENT_MODEL_ID = "local-hash-v1"
    }
}

/** Embedding model versioning and safe reindex policy. */
object EmbeddingVersions {
    fun needsReindex(storedModelId: String?, currentModelId: String): Boolean = storedModelId != currentModelId

    fun chunkText(text: String, maxChars: Int = 800): List<String> {
        require(maxChars >= 100) { "chunk size is too small" }
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        return clean.chunked(maxChars).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
