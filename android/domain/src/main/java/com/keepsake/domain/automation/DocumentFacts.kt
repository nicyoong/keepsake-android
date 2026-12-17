package com.keepsake.domain.automation

import java.time.LocalDate

/** Immutable snapshot of one document used for deterministic rule evaluation. */
data class DocumentFacts(
    val accountId: String,
    val documentId: String,
    val category: String = "UNKNOWN",
    val documentStatus: String = "ACTIVE",
    val fieldTypes: Set<String> = emptySet(),
    val confirmedFieldTypes: Set<String> = emptySet(),
    val dates: Map<String, LocalDate> = emptyMap(),
    val confirmedDates: Set<String> = emptySet(),
    val entityIds: Set<String> = emptySet(),
    val properties: Map<String, String> = emptyMap(),
)
