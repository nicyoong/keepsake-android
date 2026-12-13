package com.keepsake.feature.graph

import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphModelTest {

    @Test
    fun `every node type gets a distinct color`() {
        val colors = GraphNodeType.entries.map { GraphPalette.node(it, dark = false) }
        assertEquals(GraphNodeType.entries.size, colors.toSet().size)
    }

    @Test
    fun `relationship families share a color`() {
        assertEquals(
            GraphPalette.edge(GraphRelationshipType.ISSUED_BY),
            GraphPalette.edge(GraphRelationshipType.ISSUED_TO),
        )
        assertEquals(
            GraphPalette.edge(GraphRelationshipType.OWNED_BY),
            GraphPalette.edge(GraphRelationshipType.BELONGS_TO),
        )
        assertNotEquals(
            GraphPalette.edge(GraphRelationshipType.ISSUED_BY),
            GraphPalette.edge(GraphRelationshipType.REFERENCES),
        )
    }

    @Test
    fun `an edge label is readable and weak confidence is marked`() {
        val edge = GraphEdgeUi(
            id = "r1",
            fromId = "d1",
            toId = "e1",
            type = GraphRelationshipType.ISSUED_BY,
            confidence = 0.4f,
            documentId = null,
            evidenceQuote = null,
            isUserOwned = false,
        )
        assertEquals("issued by", edge.label)
        assertTrue(edge.isWeak)
        assertFalse(edge.copy(confidence = 0.9f).isWeak)
    }

    @Test
    fun `state helpers find edges and count connections`() {
        val edge = GraphEdgeUi(
            id = "r1",
            fromId = "d1",
            toId = "e1",
            type = GraphRelationshipType.REFERENCES,
            confidence = 1f,
            documentId = "d1",
            evidenceQuote = null,
            isUserOwned = false,
        )
        val state = GraphUiState(
            nodes = listOf(
                GraphNodeUi("d1", "Lease", GraphNodeType.DOCUMENT),
                GraphNodeUi("e1", "Acme", GraphNodeType.ORGANIZATION),
            ),
            edges = listOf(edge),
            isLoading = false,
        )
        assertFalse(state.isEmpty)
        assertEquals(1, state.connectionCount)
        assertEquals(edge, state.edge("d1", "e1", GraphRelationshipType.REFERENCES))
        assertNull(state.edge("e1", "d1", GraphRelationshipType.REFERENCES))
        assertTrue(state.copy(nodes = listOf(GraphNodeUi("d1", "Lease", GraphNodeType.DOCUMENT))).isEmpty)
    }
}
