package com.keepsake.domain.assistant
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class SyntheticRetrievalRepositoryTest {
    private val repository = SyntheticRetrievalRepository(AssistantEvaluationFixtures.all)
    @Test
    fun `synthetic retrieval filters field names, text and excluded documents`() = runTest {
        val fields = repository.fields("acct", FieldEvidenceQuery(fieldNames = setOf("expiration_date"), text = "insurance", limit = 10), emptySet())
        assertEquals(listOf("e-ins-expiry"), fields.map { it.id })
        val excluded = repository.fields("acct", FieldEvidenceQuery(fieldNames = setOf("total_amount"), text = "Invoice A", limit = 10), setOf("doc-inv-a"))
        assertTrue(excluded.none { it.documentId == "doc-inv-a" })
        val keyword = repository.keyword("acct", KeywordEvidenceQuery("invoice", limit = 10), emptySet())
        assertEquals(setOf("e-inv-a", "e-inv-b", "e-inv-c"), keyword.map { it.id }.toSet())
        assertEquals(1, repository.entities("acct", EntityEvidenceQuery("Lease Agreement"), emptySet()).size)
        assertTrue(repository.fields("acct", FieldEvidenceQuery(categories = setOf(DocumentCategory.INVOICE), limit = 10), emptySet()).all { it.category == DocumentCategory.INVOICE })
    }
}
