package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyPolicyTest {
    private class MemoryPolicy(var policy: AiProcessingPolicy = AiProcessingPolicy()) : AssistantPolicyRepository {
        override suspend fun get(accountId: String) = policy
        override suspend fun save(accountId: String, policy: AiProcessingPolicy) { this.policy = policy }
    }
    private fun item(id: String, doc: String, category: DocumentCategory? = DocumentCategory.INVOICE) = EvidenceItem(
        id = id, documentId = doc, documentVersion = 1, documentTitle = "Doc", kind = EvidenceKind.FIELD, snippet = "Total 10.00",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH, verified = true,
        strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0, category = category)

    @Test
    fun `remote processing is off by default and sensitive documents are excluded`() = runTest {
        val policy = AiProcessingPolicy()
        assertFalse(policy.allowRemoteProcessing)
        assertTrue(policy.disclosure.contains("stays on this device"))
        assertFalse(policy.allows("d1", DocumentCategory.MEDICAL))
        assertFalse(AiProcessingPolicy(excludedDocumentIds = setOf("excluded")).allows("excluded", DocumentCategory.INVOICE))
        val guard = PolicyGuard(MemoryPolicy(AiProcessingPolicy(excludedDocumentIds = setOf("secret"))))
        val kept = guard.filter("acct-a", listOf(item("a", "d1"), item("b", "secret"), item("c", "d2", DocumentCategory.MEDICAL)))
        assertEquals(listOf("a"), kept.map { it.id })
        assertFalse(guard.canUseRemote("acct-a", "remote"))
        assertEquals("Selected document snippets may be sent to remote. This is not end to end encrypted.", AiProcessingPolicy(true, "remote").disclosure)
    }
}
