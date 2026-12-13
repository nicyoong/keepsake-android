package com.keepsake.feature.graph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.graph.GraphLayoutEngine
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.GraphSlice
import com.keepsake.domain.graph.GraphStep
import com.keepsake.domain.graph.NodeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphCanvasTest {
    @get:Rule
    val compose = createComposeRule()

    private fun node(id: String, type: GraphNodeType, name: String) = GraphNode(
        id,
        type,
        name,
        createdAt = 1L,
        updatedAt = 1L,
        source = NodeSource.DOCUMENT,
    )

    private val root = node(GraphNodeIds.document("d1"), GraphNodeType.DOCUMENT, "Invoice")
    private val org = node("ent_org", GraphNodeType.ORGANIZATION, "Acme")
    private val ghost = node("ent_ghost", GraphNodeType.PERSON, "Ghost")

    private fun edge(id: String, from: String, to: String) = GraphEdgeUi(
        id = id,
        fromId = from,
        toId = to,
        type = GraphRelationshipType.ISSUED_BY,
        confidence = 0.9f,
        documentId = "d1",
        evidenceQuote = null,
        isUserOwned = false,
    )

    private val fromMissing = edge("r1", "ent_missing", root.id)
    private val toMissing = edge("r2", root.id, "ent_missing")

    private fun state(selected: String? = null) = GraphUiState(
        rootId = root.id,
        nodes = listOf(
            GraphNodeUi(root.id, root.displayName, root.type),
            GraphNodeUi(org.id, org.displayName, org.type),
        ),
        edges = listOf(fromMissing, toMissing),
        layout = GraphLayoutEngine.layout(
            GraphSlice(
                root = root,
                steps = listOf(GraphStep(root, 0), GraphStep(org, 1), GraphStep(ghost, 1)),
                relationships = emptyList(),
                truncated = false,
            ),
            ringSpacing = 50f,
            padding = 40f,
        ),
        selected = selected?.let { GraphProfileUi(it, "Acme", GraphNodeType.ORGANIZATION) },
        isLoading = false,
    )

    @Test
    fun `a tap on the root selects it`() {
        var picked: String? = null
        compose.setContent {
            KeepsakeTheme { RelationshipCanvas(state(), onSelectNode = { picked = it }) }
        }

        val point = state().layout!!.point(root.id)!!
        val density = compose.density.density
        compose.onNodeWithTag(GRAPH_CANVAS)
            .performTouchInput { click(Offset(point.x * density, point.y * density)) }

        assertEquals(root.id, picked)
    }

    @Test
    fun `a tap on empty space selects nothing`() {
        var picked: String? = null
        compose.setContent {
            KeepsakeTheme { RelationshipCanvas(state(), onSelectNode = { picked = it }) }
        }

        compose.onNodeWithTag(GRAPH_CANVAS).performTouchInput { click(Offset(2f, 2f)) }

        assertNull(picked)
    }

    @Test
    fun `a graph with no layout draws nothing`() {
        compose.setContent {
            KeepsakeTheme { RelationshipCanvas(GraphUiState(), onSelectNode = {}) }
        }

        compose.onNodeWithTag(GRAPH_CANVAS).assertDoesNotExist()
    }

    @Test
    fun `dangling edges and unlabelled nodes still draw`() {
        compose.setContent {
            KeepsakeTheme { RelationshipCanvas(state(selected = org.id), onSelectNode = {}) }
        }

        compose.onNodeWithTag(GRAPH_CANVAS).assertExists()
    }

    @Test
    fun `the palette separates node and relationship families`() {
        val nodes = GraphNodeType.values().map { GraphPalette.node(it, dark = false) }
        assertEquals(nodes.size, nodes.distinct().size)

        assertEquals(
            GraphPalette.edge(GraphRelationshipType.ISSUED_BY),
            GraphPalette.edge(GraphRelationshipType.ISSUED_TO),
        )
        assertEquals(
            GraphPalette.edge(GraphRelationshipType.EMPLOYED_BY),
            GraphPalette.edge(GraphRelationshipType.PARTICIPATED_IN),
        )
        assertTrue(GraphPalette.edge(GraphRelationshipType.RELATED_TO).alpha > 0f)
    }
}
