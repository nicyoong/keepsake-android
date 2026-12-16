package com.keepsake.domain.assistant
/** Deterministic retrieval over the synthetic evaluation corpus. No database or provider is used. */
class SyntheticRetrievalRepository(private val items: List<EvidenceItem>) : AssistantRetrievalRepository {
    private fun textMatches(item: EvidenceItem, text: String): Boolean {
        val haystack = "${item.documentTitle} ${item.snippet} ${item.value.orEmpty()} ${item.fieldName.orEmpty()}".lowercase()
        return text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }.any { it in haystack }
    }
    private fun visible(excluded: Set<String>) = items.filter { it.documentId !in excluded }
    override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { item ->
            (query.fieldNames.isEmpty() || item.fieldName in query.fieldNames) &&
                (query.categories.isEmpty() || item.category in query.categories) &&
                (query.text == null || query.text.isBlank() || textMatches(item, query.text)) &&
                (query.documentIds.isEmpty() || item.documentId in query.documentIds) &&
                (query.dateRange?.from == null || item.date == null || !item.date.isBefore(query.dateRange.from)) &&
                (query.dateRange?.to == null || item.date == null || !item.date.isAfter(query.dateRange.to))
        }.take(query.limit)
    override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { (query.categories.isEmpty() || it.category in query.categories) && textMatches(it, query.text) }.take(query.limit)
    override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { (query.categories.isEmpty() || it.category in query.categories) && textMatches(it, query.text) }.take(query.limit)
    override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { item ->
            (query.categories.isEmpty() || item.category in query.categories) &&
                (item.date != null && (query.from == null || !item.date.isBefore(query.from)) && (query.to == null || !item.date.isAfter(query.to)))
        }.take(query.limit)
    override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { it.documentTitle.contains(query.name, ignoreCase = true) }.take(query.limit)
    override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { it.documentId in query.documentIds && it.kind == EvidenceKind.FIELD }.take(query.limit)
    override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>): List<EvidenceItem> =
        visible(excludedDocumentIds).filter { it.documentId in documentIds }
}
