package com.keepsake.domain.intelligence

/**
 * One weighted classification signal. A weight of 3 is a strong heading or structured
 * field, 2 is supporting context and 1 is a weak mention.
 */
data class ClassificationRule(
    val category: DocumentCategory,
    val name: String,
    val weight: Int,
    val pattern: Regex,
) {
    init {
        require(weight in 1..3) { "weight must be between 1 and 3" }
    }
}

/** Produces a classification from local input. */
interface DocumentClassifier {
    fun classify(input: ClassificationInput): ClassificationResult
}

/**
 * Optional future classifier, for example an on-device model. It must never need the
 * network in this milestone and its result is not treated as calibrated.
 */
interface ClassificationProvider {
    fun classify(input: ClassificationInput): ClassificationResult?
}
