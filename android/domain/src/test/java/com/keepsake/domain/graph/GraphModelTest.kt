package com.keepsake.domain.graph

import com.keepsake.core.model.EntityKind
import com.keepsake.domain.intelligence.ReviewStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class GraphModelTest {

    @Test
    fun `entity kinds map to stable node types`() {
        assertEquals(GraphNodeType.PERSON, GraphNodeType.fromEntityKind(EntityKind.PERSON))
        assertEquals(GraphNodeType.ORGANIZATION, GraphNodeType.fromEntityKind(EntityKind.ORG))
        assertEquals(GraphNodeType.ASSET, GraphNodeType.fromEntityKind(EntityKind.ASSET))
        assertEquals(
            GraphNodeType.FINANCIAL_ACCOUNT,
            GraphNodeType.fromEntityKind(EntityKind.FINANCIAL_ACCOUNT),
        )
        assertEquals(GraphNodeType.CUSTOM, GraphNodeType.fromEntityKind(EntityKind.AMOUNT))
        assertEquals(GraphNodeType.CUSTOM, GraphNodeType.fromStorage("unknown"))
        assertEquals(GraphNodeType.ORGANIZATION, GraphNodeType.fromStorage("ORG"))
        assertEquals(GraphNodeType.CUSTOM, GraphNodeType.fromStorage("GENERIC"))
    }

    @Test
    fun `document event and entity ids do not collide`() {
        assertEquals("document:d1", GraphNodeIds.document("d1"))
        assertEquals("event:e1", GraphNodeIds.event("e1"))
        assertEquals("ent1", GraphNodeIds.entity("ent1"))
        assertEquals("d1", GraphNodeIds.rawId(GraphNodeIds.document("d1")))
        assertEquals("e1", GraphNodeIds.rawId(GraphNodeIds.event("e1")))
        assertEquals("ent1", GraphNodeIds.rawId("ent1"))
        assertEquals(GraphNodeType.DOCUMENT, GraphNodeIds.typeOf("document:d1"))
        assertEquals(GraphNodeType.EVENT, GraphNodeIds.typeOf("event:e1"))
        assertNull(GraphNodeIds.typeOf("ent1"))
        assertTrue(GraphNodeIds.isDocument("document:d1"))
        assertFalse(GraphNodeIds.isEvent("document:d1"))
    }

    @Test
    fun `symmetry is explicit per relationship type`() {
        assertTrue(GraphRelationshipType.RELATED_TO.isSymmetric)
        assertTrue(GraphRelationshipType.ASSOCIATED_WITH.isSymmetric)
        assertFalse(GraphRelationshipType.ISSUED_BY.isSymmetric)
        assertEquals(
            GraphRelationshipType.COVERED_BY,
            GraphRelationshipType.fromStorage("covered_by"),
        )
        assertNull(GraphRelationshipType.fromStorage("not_a_type"))
    }

    @Test
    fun `a relationship exposes its direction and rejects bad confidence`() {
        val edge = GraphRelationship(
            id = "r1",
            sourceNodeId = "document:d1",
            sourceNodeType = GraphNodeType.DOCUMENT,
            targetNodeId = "ent1",
            targetNodeType = GraphNodeType.ORGANIZATION,
            type = GraphRelationshipType.ISSUED_BY,
            verification = ReviewStatus.CONFIRMED,
            documentId = "d1",
            confidence = 0.9f,
            createdAt = 1L,
            updatedAt = 1L,
        )

        assertEquals("ent1", edge.otherEnd("document:d1"))
        assertEquals("document:d1", edge.otherEnd("ent1"))
        assertNull(edge.otherEnd("ent2"))
        assertTrue(edge.touches("ent1"))
        assertFalse(edge.isRejected)
        assertFalse(edge.isUserOwned)

        val failure = runCatching {
            edge.copy(confidence = 2f)
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun `a node requires an identity and a display name`() {
        val node = GraphNode(
            id = "document:d1",
            type = GraphNodeType.DOCUMENT,
            displayName = "Lease",
            createdAt = 1L,
            updatedAt = 2L,
            source = NodeSource.DOCUMENT,
        )

        assertTrue(node.isDocument)
        assertEquals(GraphNodeType.PERSON, GraphNodeType.fromStorage("person"))
        assertTrue(runCatching { node.copy(displayName = " ") }.isFailure)
    }
}
