package com.keepsake.domain.assistant

/** Documented ranking, deduplication and version selection for hybrid retrieval. */
object EvidenceRanking {
    private fun sourceBonus(item: EvidenceItem): Double = when (item.sourceType) {
        EvidenceSourceType.USER_CONFIRMED -> 0.30
        EvidenceSourceType.INFERRED_RELATIONSHIP -> -0.05
        else -> 0.0
    }

    private fun strategyWeight(strategy: RetrievalStrategy): Double = when (strategy) {
        RetrievalStrategy.STRUCTURED_FIELDS -> 0.25
        RetrievalStrategy.RECONCILIATION -> 0.22
        RetrievalStrategy.TIMELINE -> 0.20
        RetrievalStrategy.KEYWORD_SEARCH -> 0.15
        RetrievalStrategy.ENTITY_GRAPH -> 0.12
        RetrievalStrategy.SEMANTIC_SEARCH -> 0.10
    }

    fun score(item: EvidenceItem): Double =
        item.baseScore + sourceBonus(item) + strategyWeight(item.strategy) + if (item.verified) 0.05 else 0.0

    fun rank(items: List<EvidenceItem>, limit: Int): List<EvidenceItem> {
        require(limit >= 1) { "limit must be positive" }
        val deduped = items.groupBy { it.id }.map { (_, group) -> group.maxByOrNull(::score)!! }
        val versioned = deduped.groupBy(::versionKey).flatMap { (_, group) -> keepLatestVersion(group) }
        return versioned.sortedWith(
            compareByDescending<EvidenceItem>(::score)
                .thenByDescending { it.verified }
                .thenBy { it.documentId }
                .thenBy { it.id },
        ).take(limit)
    }

    private fun versionKey(item: EvidenceItem): String = when {
        item.kind == EvidenceKind.FIELD && item.fieldName != null -> "${item.documentId}|field|${item.fieldName}"
        item.kind == EvidenceKind.TEXT_MATCH && item.chunkId != null -> "${item.documentId}|chunk|${item.chunkId}"
        else -> "${item.id}|single"
    }

    private fun keepLatestVersion(group: List<EvidenceItem>): List<EvidenceItem> {
        val kind = group.first().kind
        if (kind != EvidenceKind.FIELD && kind != EvidenceKind.TEXT_MATCH) return group
        val top = group.maxOf { it.documentVersion }
        return group.filter { it.documentVersion == top }
    }
}
