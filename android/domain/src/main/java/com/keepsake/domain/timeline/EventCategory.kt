package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.EventType

/**
 * Product level meaning of a dated event. [deadline] marks categories the user must act
 * on before the date passes, so reminders default on only for those.
 */
enum class EventCategory(val label: String, val deadline: Boolean) {
    PAYMENT_DUE("Payment due", true),
    INVOICE_ISSUED("Invoice issued", false),
    CONTRACT_EFFECTIVE("Contract effective", false),
    CONTRACT_EXPIRATION("Contract expiration", true),
    POLICY_RENEWAL("Policy renewal", true),
    WARRANTY_EXPIRATION("Warranty expiration", true),
    APPOINTMENT("Appointment", true),
    SUBSCRIPTION_RENEWAL("Subscription renewal", true),
    TAX_DEADLINE("Tax deadline", true),
    TRAVEL_DATE("Travel date", false),
    PURCHASE_DATE("Purchase date", false),
    DOCUMENT_ISSUED("Document issued", false),
    CUSTOM("Custom event", false),
    ;

    companion object {
        /**
         * Maps an extracted event to a category. A renewal keeps the neutral contract
         * meaning unless the document says insurance or subscription.
         */
        fun from(type: EventType?, document: DocumentCategory?): EventCategory = when (type) {
            EventType.PAYMENT_DUE -> PAYMENT_DUE
            EventType.INVOICE_ISSUE -> INVOICE_ISSUED
            EventType.CONTRACT_EFFECTIVE -> CONTRACT_EFFECTIVE
            EventType.CONTRACT_EXPIRATION -> when (document) {
                DocumentCategory.TAX -> TAX_DEADLINE
                else -> CONTRACT_EXPIRATION
            }
            EventType.RENEWAL -> when (document) {
                DocumentCategory.INSURANCE -> POLICY_RENEWAL
                DocumentCategory.RECEIPT -> SUBSCRIPTION_RENEWAL
                else -> CONTRACT_EXPIRATION
            }
            EventType.COVERAGE_START -> CONTRACT_EFFECTIVE
            EventType.COVERAGE_END -> POLICY_RENEWAL
            EventType.APPOINTMENT -> APPOINTMENT
            EventType.TRANSACTION -> PURCHASE_DATE
            EventType.DOCUMENT_DATE -> DOCUMENT_ISSUED
            null -> CUSTOM
        }
    }
}
