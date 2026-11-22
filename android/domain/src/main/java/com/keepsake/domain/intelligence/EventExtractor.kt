package com.keepsake.domain.intelligence

import java.time.LocalDate

/**
 * Turns date fields into events. Events are date only and never gain an instant. The id
 * is deterministic per document, type and date so reprocessing replaces the same rows.
 */
object EventExtractor {
    fun extract(
        documentId: String,
        category: DocumentCategory,
        fields: List<ExtractedField>,
    ): List<ExtractedEvent> = fields.mapNotNull { field ->
        val type = EventTypeMapping.typeFor(category, field.name) ?: return@mapNotNull null
        val date = runCatching { LocalDate.parse(field.normalizedValue) }.getOrNull()
            ?: return@mapNotNull null
        ExtractedEvent(
            id = "$documentId:event:${type.name.lowercase()}:$date",
            type = type,
            date = date,
            title = type.label,
            confidence = field.confidence,
            status = field.status,
            evidence = field.evidence,
        )
    }.distinctBy { it.id }
}
