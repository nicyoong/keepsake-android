package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.FieldLabels

/** One structured field across the compared documents. */
data class ComparisonRow(
    val fieldName: String,
    val label: String,
    val byDocument: Map<String, EvidenceItem>,
) {
    val agrees: Boolean
        get() = byDocument.values.map { it.normalizedValue ?: it.value ?: it.snippet }.distinct().size <= 1
}

/** Deterministic comparison of structured fields. No model is needed to tell values apart. */
data class ComparisonResult(
    val documents: Map<String, String>,
    val rows: List<ComparisonRow>,
) {
    val complete: Boolean get() = documents.size >= 2

    val differences: List<ComparisonRow> get() = rows.filterNot { it.agrees }
}

class DocumentComparator {
    fun compare(items: List<EvidenceItem>): ComparisonResult {
        val documents = items.map { it.documentId to it.documentTitle }.distinctBy { it.first }.toMap()
        val rows = items.filter { it.kind == EvidenceKind.FIELD && it.fieldName != null && it.value != null }
            .groupBy { it.fieldName!! }
            .map { (name, group) ->
                val firstByDocument = group.groupBy { it.documentId }.mapValues { entry -> entry.value.first() }
                ComparisonRow(name, FieldLabels[name] ?: name, firstByDocument)
            }
            .sortedBy { it.fieldName }
        return ComparisonResult(documents, rows)
    }
}
