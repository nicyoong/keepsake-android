package com.keepsake.domain.intelligence

/**
 * Explicit thresholds, documented rather than tuned silently: HIGH needs a score of 8,
 * a margin of 4 and at least two strong signals; MEDIUM needs 4 and a margin of 2; LOW
 * is any other positive score. A margin under 2 marks the result as ambiguous. These
 * are rule strengths, not probabilities.
 */
object ClassificationDecision {

    fun decide(scores: List<ClassificationScore>, hasText: Boolean): ClassificationResult {
        if (!hasText) {
            return ClassificationResult(
                DocumentCategory.UNKNOWN,
                Confidence.LOW,
                ExtractionMethod.RULE,
                true,
            )
        }
        val top = scores.firstOrNull()
        if (top == null || top.score == 0) {
            return ClassificationResult(
                DocumentCategory.GENERAL,
                Confidence.LOW,
                ExtractionMethod.RULE,
                false,
                listOf("no strong signal"),
            )
        }
        val second = scores.getOrNull(1)?.score ?: 0
        val margin = top.score - second
        val confidence = when {
            top.score >= 8 && margin >= 4 && top.signals.size >= 2 -> Confidence.HIGH
            top.score >= 4 && margin >= 2 -> Confidence.MEDIUM
            else -> Confidence.LOW
        }
        return ClassificationResult(
            category = top.category,
            confidence = confidence,
            method = ExtractionMethod.RULE,
            reviewRequired = margin < 2,
            rationale = top.signals,
        )
    }
}
