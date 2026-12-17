package com.keepsake.domain.assistant

/** An explicit, inspectable retrieval plan built from a typed query. */
data class RetrievalPlan(
    val intent: AssistantIntent,
    val strategies: List<RetrievalStrategy>,
    val parameters: QueryParameters,
    val rationale: String,
    val limit: Int = DEFAULT_LIMIT,
) {
    init {
        require(strategies == strategies.distinct()) { "strategies must be unique" }
        require(intent == AssistantIntent.GENERAL_INFORMATION || strategies.isNotEmpty()) {
            "a personal question needs a retrieval strategy"
        }
        require(limit in 1..MAX_LIMIT) { "limit must be between 1 and $MAX_LIMIT" }
    }

    companion object {
        const val DEFAULT_LIMIT = 10
        const val MAX_LIMIT = 20
    }
}

/** A contradiction between two pieces of evidence. Both sides stay visible. */
data class EvidenceConflict(
    val fieldName: String,
    val label: String,
    val left: EvidenceItem,
    val right: EvidenceItem,
    val explanation: String,
) {
    init {
        require(left.documentId != right.documentId) { "a conflict needs two documents" }
        require(explanation.isNotBlank()) { "a conflict needs an explanation" }
    }
}

/** Everything one retrieval call produced, including gaps and policy rejections. */
data class RetrievalResult(
    val plan: RetrievalPlan,
    val items: List<EvidenceItem>,
    val conflicts: List<EvidenceConflict> = emptyList(),
    val gaps: List<String> = emptyList(),
    val strategiesUsed: Set<RetrievalStrategy> = emptySet(),
    val candidates: Int = items.size,
    val rejectedByPolicy: Int = 0,
) {
    init {
        require(items.size <= plan.limit) { "retrieved items exceed the plan limit" }
        require(items.map { it.id }.distinct().size == items.size) { "evidence ids must be unique" }
    }

    fun item(id: String): EvidenceItem? = items.firstOrNull { it.id == id }

    fun byDocument(): Map<String, List<EvidenceItem>> = items.groupBy { it.documentId }

    val isEmpty: Boolean get() = items.isEmpty()
}
