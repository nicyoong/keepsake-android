package com.keepsake.core.database
import com.keepsake.domain.assistant.AmountOperator
import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.FieldEvidenceQuery
import java.math.BigDecimal
/** Structured field and document evidence source backed by Room. */
class AssistantStructuredSource(
    private val dao: AssistantRetrievalDao,
    private val scope: AssistantAccountScope,
) {
    suspend fun fields(accountId: String, query: FieldEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val names = query.fieldNames.toList().ifEmpty { listOf(NONE) }; val categories = query.categories.map { it.name }.ifEmpty { listOf(NONE) }; val docIds = query.documentIds.ifEmpty { listOf(NONE) }
        val rows = dao.fields(names, query.fieldNames.size, categories, query.categories.size, docIds, query.documentIds.size, MAX_ROWS)
        var items = rows.map(AssistantEvidenceMapper::field).filter { it.documentId !in excluded && matches(it, query) }
        if (query.latestOnly && items.isNotEmpty()) {
            val newest = items.maxOf { it.documentTimestamp }
            items = items.filter { it.documentTimestamp == newest }
        }
        return items.take(query.limit)
    }
    suspend fun documents(accountId: String, documentIds: List<String>, excluded: Set<String>, limit: Int): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val ids = documentIds.filter { it !in excluded }.distinct()
        if (ids.isEmpty()) return emptyList()
        return dao.documents(ids, ids.size, limit).map(AssistantEvidenceMapper::document)
    }
    private fun matches(item: EvidenceItem, q: FieldEvidenceQuery): Boolean {
        val range = q.dateRange
        if (range != null) {
            val date = item.date ?: item.documentDate ?: return false
            if (!range.contains(date)) return false
        }
        val amount = q.amount
        if (amount != null) {
            val value = parse(item.value ?: item.normalizedValue) ?: return false
            if (amount.currency != null && amount.currency != item.currency) return false
            val cmp = value.compareTo(amount.amount)
            val ok = when (amount.operator) {
                AmountOperator.AT_LEAST -> cmp >= 0
                AmountOperator.AT_MOST -> cmp <= 0
                AmountOperator.EQUAL -> cmp == 0
            }
            if (!ok) return false
        }
        val text = q.text
        if (text != null && q.fieldNames.isEmpty()) {
            val tokens = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
            val hay = "${item.documentTitle} ${item.fieldName.orEmpty()} ${item.value.orEmpty()} ${item.snippet}".lowercase()
            if (tokens.isNotEmpty() && tokens.none { it in hay }) return false
        }
        return true
    }
    private fun parse(raw: String?): BigDecimal? =
        raw?.replace(",", "")?.trim()?.let { runCatching { BigDecimal(it) }.getOrNull() }
    companion object {
        private const val NONE = "__none__"
        private const val MAX_ROWS = 500
    }
}
