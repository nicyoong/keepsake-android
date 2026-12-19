package com.keepsake.server.domain.automation

import java.time.LocalDate

/** Builds document facts from a small event payload without document contents. */
fun factsFromEvent(event: DomainEvent, documentId: String): DocumentFacts? {
    val field = event.payload["fieldName"] ?: return null
    val date = event.payload["date"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    val confirmed = event.type == EventType.EXTRACTED_FIELD_CONFIRMED || event.type == EventType.EXTRACTED_FIELD_UPDATED
    return DocumentFacts(
        accountId = event.accountId, documentId = documentId, category = event.payload["category"] ?: "UNKNOWN",
        fieldTypes = setOf(field), confirmedFieldTypes = if (confirmed) setOf(field) else emptySet(),
        dates = mapOf(field to date), confirmedDates = if (confirmed) setOf(field) else emptySet(),
    )
}
