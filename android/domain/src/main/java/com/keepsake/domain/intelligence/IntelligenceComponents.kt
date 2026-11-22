package com.keepsake.domain.intelligence

/** The local components used when no replacement is injected. */
object IntelligenceComponents {
    fun extractors(): List<MetadataExtractor> = listOf(
        CommonMetadataExtractor(),
        DocumentDateExtractor(),
        ContactCurrencyExtractor(),
        InvoiceExtractor(),
        ReceiptExtractor(),
        ContractExtractor(),
        ContractPartyExtractor(),
        FinancialStatementExtractor(),
        BankStatementExtractor(),
        InsuranceExtractor(),
    )

    fun recognizers(): List<EntityRecognizer> = listOf(
        PersonOrgRecognizer(),
        LocationProductRecognizer(),
    )
}
