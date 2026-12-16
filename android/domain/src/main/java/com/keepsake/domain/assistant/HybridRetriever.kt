package com.keepsake.domain.assistant

/** Runs an explicit retrieval plan across all strategies and ranks the combined evidence. */
class HybridRetriever(private val repository: AssistantRetrievalRepository) {
    suspend fun retrieve(
        accountId: String,
        plan: RetrievalPlan,
        excludedDocumentIds: Set<String> = emptySet(),
    ): RetrievalResult {
        val items = mutableListOf<EvidenceItem>()
        val gaps = mutableListOf<String>()
        val used = LinkedHashSet<RetrievalStrategy>()
        var candidates = 0
        for (strategy in plan.strategies) {
            runCatching { execute(accountId, strategy, plan, excludedDocumentIds) }
                .onSuccess { found -> used += strategy; candidates += found.size; items += found }
                .onFailure { gaps += "retrieval_failed:${strategy.name}" }
        }
        val focus = plan.parameters.documentIds
        if (focus.isNotEmpty()) {
            runCatching { repository.documents(accountId, focus, excludedDocumentIds) }
                .onSuccess { found -> candidates += found.size; items += found }
                .onFailure { gaps += "retrieval_failed:DOCUMENTS" }
        }
        return RetrievalResult(
            plan = plan,
            items = EvidenceRanking.rank(items, plan.limit),
            gaps = gaps,
            strategiesUsed = used,
            candidates = candidates,
        )
    }

    private suspend fun execute(
        accountId: String,
        strategy: RetrievalStrategy,
        plan: RetrievalPlan,
        excluded: Set<String>,
    ): List<EvidenceItem> {
        val p = plan.parameters
        val text = p.searchText ?: p.entityName ?: p.categories.joinToString(" ") { it.label }.ifBlank { null }
        return when (strategy) {
            RetrievalStrategy.STRUCTURED_FIELDS -> repository.fields(accountId, FieldEvidenceQuery(p.fieldNames, p.categories, p.searchText, p.dateRange, p.amount, p.latestOnly, p.documentIds, plan.limit * 2), excluded)
            RetrievalStrategy.KEYWORD_SEARCH -> text?.let { repository.keyword(accountId, KeywordEvidenceQuery(it, p.categories, plan.limit), excluded) }.orEmpty()
            RetrievalStrategy.SEMANTIC_SEARCH -> text?.let { repository.semantic(accountId, SemanticEvidenceQuery(it, p.categories, plan.limit), excluded) }.orEmpty()
            RetrievalStrategy.ENTITY_GRAPH -> p.entityName?.let { repository.entities(accountId, EntityEvidenceQuery(it, plan.limit), excluded) }.orEmpty()
            RetrievalStrategy.TIMELINE -> repository.timeline(accountId, TimelineEvidenceQuery(p.categories, p.dateRange?.from, p.dateRange?.to, plan.limit), excluded)
            RetrievalStrategy.RECONCILIATION -> if (p.documentIds.isEmpty()) emptyList() else repository.conflicts(accountId, ConflictEvidenceQuery(p.documentIds.toSet(), plan.limit), excluded)
        }
    }
}
