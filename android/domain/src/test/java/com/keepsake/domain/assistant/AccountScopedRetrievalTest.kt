package com.keepsake.domain.assistant

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountScopedRetrievalTest {
    private class RecordingRepository : AssistantRetrievalRepository {
        var calls = 0
        override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> {
            calls++
            return emptyList()
        }
        override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> {
            calls++
            return emptyList()
        }
        override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
        override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
        override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
        override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
        override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    }

    @Test
    fun `a foreign account never reaches the retrieval delegate`() = runTest {
        val delegate = RecordingRepository()
        val scoped = AccountScopedRetrieval(delegate) { "acct-a" }
        assertTrue(scoped.fields("acct-b", FieldEvidenceQuery(), emptySet()).isEmpty())
        assertEquals(0, delegate.calls)
        scoped.fields("acct-a", FieldEvidenceQuery(), emptySet())
        assertEquals(1, delegate.calls)
        scoped.keyword("", KeywordEvidenceQuery("invoice"), emptySet())
        assertEquals(1, delegate.calls)
    }
}
