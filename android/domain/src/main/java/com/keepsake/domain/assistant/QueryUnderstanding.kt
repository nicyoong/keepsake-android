package com.keepsake.domain.assistant

import java.time.LocalDate

/** One result type for the query understanding stage. */
sealed interface UnderstandingResult {
    data object Empty : UnderstandingResult
    data class TooLong(val message: String) : UnderstandingResult
    data class Ready(val query: InterpretedQuery) : UnderstandingResult
}

/** Combines normalization, intent classification and parameter extraction. */
class QueryUnderstanding(
    private val classifier: IntentClassifier = IntentClassifier(),
    private val extractor: QueryParameterExtractor = QueryParameterExtractor(),
    private val today: () -> LocalDate = LocalDate::now,
) {
    fun understand(question: String): UnderstandingResult {
        if (!QueryNormalizer.lengthOk(question)) {
            return UnderstandingResult.TooLong(TOO_LONG)
        }
        val normalized = QueryNormalizer.normalize(question)
        if (normalized.isBlank()) return UnderstandingResult.Empty
        val intent = classifier.classify(normalized)
        val parameters = extractor.extract(normalized, intent)
        return UnderstandingResult.Ready(
            InterpretedQuery(
                raw = question.trim(),
                normalized = normalized,
                intent = intent,
                parameters = parameters,
                suspectedInjection = QueryNormalizer.suspectedInjection(question),
            ),
        )
    }

    companion object {
        const val TOO_LONG = "The question is too long"
    }
}
