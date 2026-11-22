package com.keepsake.domain.intelligence

/**
 * Rule first classifier. A provider is consulted only when the rules are low confidence
 * or ambiguous. Provider output is capped at MEDIUM and always asks for review, because
 * no provider calibration has been established.
 */
class RuleBasedClassifier(
    private val rules: List<ClassificationRule> = DefaultClassificationRules.all,
    private val provider: ClassificationProvider? = null,
) : DocumentClassifier {

    override fun classify(input: ClassificationInput): ClassificationResult {
        val local = ClassificationDecision.decide(
            ClassificationScoring.score(input.text, rules),
            input.text.isNotBlank(),
        )
        if (provider == null || (local.confidence != Confidence.LOW && !local.reviewRequired)) {
            return local
        }
        val candidate = provider.classify(input) ?: return local
        return candidate.copy(
            method = ExtractionMethod.PROVIDER,
            confidence = if (candidate.confidence == Confidence.HIGH) {
                Confidence.MEDIUM
            } else {
                candidate.confidence
            },
            reviewRequired = true,
        )
    }
}
