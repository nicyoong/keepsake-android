package com.keepsake.domain.intelligence

/** Weighted evidence for one category. [signals] holds rule names, never document text. */
data class ClassificationScore(
    val category: DocumentCategory,
    val score: Int,
    val signals: List<String>,
)

/** Sums distinct rule weights per category and returns the strongest first. */
object ClassificationScoring {
    fun score(text: String, rules: List<ClassificationRule>): List<ClassificationScore> =
        rules.filter { it.pattern.containsMatchIn(text) }
            .groupBy { it.category }
            .map { (category, matched) ->
                ClassificationScore(
                    category = category,
                    score = matched.sumOf { it.weight },
                    signals = matched.map { it.name },
                )
            }
            .sortedWith(compareByDescending<ClassificationScore> { it.score }.thenBy { it.category.name })
}
