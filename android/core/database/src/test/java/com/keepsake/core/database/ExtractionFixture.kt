package com.keepsake.core.database

internal object ExtractionFixture {
    fun field(id: String, documentId: String = "d1") = ExtractedFieldEntity(
        id, documentId, "total_amount", "Total amount", 1, "1,250.00", "1250.00", "MYR",
        "HIGH", "PATTERN", "MACHINE", 1, "d1:c0", 4, 20, "Total RM 1,250.00", 1, 1_000L, 1_000L,
    )

    fun analysis(documentId: String) = DocumentAnalysisEntity(
        documentId = documentId,
        category = "INVOICE",
        categoryConfidence = "HIGH",
        categoryMethod = "RULE",
        categoryStatus = "MACHINE",
        reviewRequired = false,
        issuesJson = "[]",
        extractorVersion = "intelligence-1",
        extractionVersion = 1,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )
}
