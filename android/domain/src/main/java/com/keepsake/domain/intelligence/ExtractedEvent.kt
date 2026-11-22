package com.keepsake.domain.intelligence

import java.time.LocalDate

/** Event meanings the extractors can assign to a date. */
enum class EventType(val label: String) {
    INVOICE_ISSUE("Invoice date"),
    PAYMENT_DUE("Payment due"),
    CONTRACT_EFFECTIVE("Effective date"),
    CONTRACT_EXPIRATION("Expiration date"),
    RENEWAL("Renewal date"),
    TRANSACTION("Transaction date"),
    COVERAGE_START("Coverage start"),
    COVERAGE_END("Coverage end"),
    APPOINTMENT("Appointment"),
    DOCUMENT_DATE("Document date"),
}

/**
 * A date only or timestamp event backed by document text. Date only values stay
 * [LocalDate] and are never converted to a UTC instant.
 */
data class ExtractedEvent(
    val id: String,
    val type: EventType,
    val date: LocalDate?,
    val startAt: Long? = null,
    val title: String,
    val confidence: Confidence,
    val status: ReviewStatus = ReviewStatus.MACHINE,
    val evidence: Evidence? = null,
)
