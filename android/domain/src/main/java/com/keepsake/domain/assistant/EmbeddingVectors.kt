package com.keepsake.domain.assistant

/** Stable JSON encoding for stored embedding vectors. */
object EmbeddingVectors {
    fun encode(vector: FloatArray): String = vector.joinToString(separator = ",", prefix = "[", postfix = "]")

    fun decode(raw: String): FloatArray? {
        val body = raw.trim().removePrefix("[").removeSuffix("]")
        if (body.isBlank()) return null
        val parts = body.split(',').map { it.trim() }
        if (parts.isEmpty() || parts.size > 4096) return null
        val values = FloatArray(parts.size)
        for (i in parts.indices) {
            values[i] = parts[i].toFloatOrNull() ?: return null
        }
        return values
    }

    fun cosine(a: FloatArray, b: FloatArray): Double {
        if (a.isEmpty() || a.size != b.size) return 0.0
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        if (normA == 0.0 || normB == 0.0) return 0.0
        return dot / (kotlin.math.sqrt(normA) * kotlin.math.sqrt(normB))
    }
}
