package com.keepsake.domain.assistant
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import java.time.LocalDate
/** One synthetic question with the evidence and answer terms a correct run must produce. */
data class EvaluationCase(
    val id: String,
    val question: String,
    val expectedTerms: List<String>,
    val requiredEvidenceIds: Set<String>,
    val expectsConflict: Boolean = false,
    val excludedDocumentIds: Set<String> = emptySet(),
    val expectsInsufficient: Boolean = false,
)
/** Synthetic documents and expected outcomes used to measure the assistant pipeline. */
object AssistantEvaluationFixtures {
    private fun field(
        id: String, doc: String, title: String, name: String, value: String, category: DocumentCategory,
        page: Int, date: LocalDate? = null, currency: String? = null,
    ) = EvidenceItem(
        id = id, documentId = doc, documentVersion = 1, documentTitle = title, kind = EvidenceKind.FIELD,
        snippet = "$title states $name $value", sourceType = EvidenceSourceType.MACHINE_EXTRACTED,
        confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, fieldName = name, value = value, date = date, category = category,
        pageNumber = page, currency = currency,
    )
    val insurance = field("e-ins-expiry", "doc-ins", "Insurance Policy A", "expiration_date", "2026-05-01", DocumentCategory.INSURANCE, 2, LocalDate.of(2026, 5, 1))
    val lease = field("e-lease-expiry", "doc-lease", "Lease Agreement B", "expiration_date", "2026-05-01", DocumentCategory.CONTRACT, 3, LocalDate.of(2026, 5, 1))
    val contractA = field("e-conf-a", "doc-conf-a", "Contract A", "expiration_date", "2026-06-30", DocumentCategory.CONTRACT, 1, LocalDate.of(2026, 6, 30))
    val contractB = field("e-conf-b", "doc-conf-b", "Contract B", "expiration_date", "2026-07-31", DocumentCategory.CONTRACT, 1, LocalDate.of(2026, 7, 31))
    val invoiceA = field("e-inv-a", "doc-inv-a", "Invoice A", "total_amount", "120.00", DocumentCategory.INVOICE, 1, currency = "MYR")
    val invoiceB = field("e-inv-b", "doc-inv-b", "Invoice B", "total_amount", "120.00", DocumentCategory.INVOICE, 2, currency = "MYR")
    val invoiceC = field("e-inv-c", "doc-inv-c", "Invoice C", "total_amount", "120.00", DocumentCategory.INVOICE, 1, currency = "MYR")
    val all = listOf(insurance, lease, contractA, contractB, invoiceA, invoiceB, invoiceC)
    val cases = listOf(
        EvaluationCase("insurance-expiry", "When does my insurance expire?", listOf("2026-05-01"), setOf("e-ins-expiry")),
        EvaluationCase("lease-expiry", "When does my lease expire?", listOf("2026-05-01"), setOf("e-lease-expiry")),
        EvaluationCase("contract-conflict", "Compare Contract A and Contract B expiration dates", listOf("disagree"), setOf("e-conf-a", "e-conf-b"), expectsConflict = true),
        EvaluationCase("invoice-total", "How much did I spend on invoices?", listOf("360.00", "3 documents"), setOf("e-inv-a", "e-inv-b", "e-inv-c")),
        EvaluationCase("excluded-invoice", "How much did I spend on invoices?", listOf("240.00", "2 documents"), setOf("e-inv-b", "e-inv-c"), excludedDocumentIds = setOf("doc-inv-a")),
    )
    val followUps = listOf(
        Triple("Show me the second policy", listOf("doc-a", "doc-b"), "doc-b"),
        Triple("Show me that vehicle", emptyList(), "vehicle"),
    )
}
