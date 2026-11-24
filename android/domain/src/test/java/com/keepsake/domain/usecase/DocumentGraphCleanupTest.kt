package com.keepsake.domain.usecase

import com.keepsake.core.common.Result
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.graph.GraphEditor
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.RelationshipDraft
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class DocumentGraphCleanupTest {
    private val documents = mockk<DocumentRepository>()
    private val graph = CapturingGraphEditor()

    @Test
    fun `deleting documents removes their graph edges`() = runTest {
        coEvery { documents.softDeleteMany(listOf("d1", "d2"), 10L) } returns 2

        val result = DeleteDocuments(documents, graph)(listOf("d1", "d2"), 10L)

        assertTrue(result is Result.Success)
        assertEquals(listOf("d1", "d2"), graph.deletedDocuments)
    }

    @Test
    fun `a delete that matched nothing does not touch the graph`() = runTest {
        coEvery { documents.softDeleteMany(listOf("d1"), 10L) } returns 0

        val result = DeleteDocuments(documents, graph)(listOf("d1"), 10L)

        assertTrue(result is Result.Failure)
        assertTrue(graph.deletedDocuments.isEmpty())
    }

    private class CapturingGraphEditor : GraphEditor {
        val deletedDocuments = mutableListOf<String>()

        override suspend fun deleteDocumentRelationships(documentId: String): Int {
            deletedDocuments += documentId
            return 1
        }

        override suspend fun createRelationship(draft: RelationshipDraft, at: Long): String? = null
        override suspend fun updateRelationshipType(
            relationshipId: String,
            type: GraphRelationshipType,
            at: Long,
        ): Boolean = false

        override suspend fun deleteRelationship(relationshipId: String, at: Long): Boolean = false
        override suspend fun confirmRelationship(relationshipId: String, at: Long): Boolean = false
        override suspend fun rejectRelationship(relationshipId: String, at: Long): Boolean = false
        override suspend fun mergeEntities(sourceId: String, targetId: String, at: Long): String? = null
        override suspend fun undoMerge(mergeId: String, at: Long): Boolean = false
    }
}
