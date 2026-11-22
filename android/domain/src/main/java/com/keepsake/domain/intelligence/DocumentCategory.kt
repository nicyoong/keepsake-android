package com.keepsake.domain.intelligence

/** Document categories the local classifier can report. */
enum class DocumentCategory(val label: String) {
    INVOICE("Invoice"),
    RECEIPT("Receipt"),
    CONTRACT("Contract"),
    FINANCIAL_STATEMENT("Financial statement"),
    BANK_STATEMENT("Bank statement"),
    INSURANCE("Insurance document"),
    IDENTITY("Identity document"),
    MEDICAL("Medical document"),
    TAX("Tax document"),
    LETTER("Letter"),
    REPORT("Report"),
    ACADEMIC("Academic document"),
    GENERAL("General document"),
    UNKNOWN("Unknown"),
    ;

    companion object {
        fun fromCode(code: String): DocumentCategory? = entries.firstOrNull { it.name == code }
    }
}
