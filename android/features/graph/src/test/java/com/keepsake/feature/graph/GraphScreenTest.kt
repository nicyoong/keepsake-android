package com.keepsake.feature.graph

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.graph.GraphFilter
import com.keepsake.domain.graph.GraphLayoutEngine
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationship
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.GraphSlice
import com.keepsake.domain.graph.GraphStep
import com.keepsake.domain.graph.NodeSource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val root = GraphNode(
        GraphNodeIds.document("d1"),
        GraphNodeType.DOCUMENT,
        "Invoice",
        createdAt = 1L,
        updatedAt = 1L,
        source = NodeSource.DOCUMENT,
    )
    private val org = GraphNode(
        "ent_org",
        GraphNodeType.ORGANIZATION,
        "Acme",
        createdAt = 1L,
        updatedAt = 1L,
        source = NodeSource.ENTITY,
    )
    private val edge = GraphEdgeUi(
        id = "r1",
        fromId = root.id,
        toId = org.id,
        type = GraphRelationshipType.ISSUED_BY,
        confidence = 0.9f,
        documentId = "d1",
        evidenceQuote = "Acme Corp",
        isUserOwned = false,
    )

    private fun state(showList: Boolean = true) = GraphUiState(
        rootId = root.id,
        filter = GraphFilter(),
        nodes = listOf(
            GraphNodeUi(root.id, root.displayName, root.type),
            GraphNodeUi(org.id, org.displayName, org.type),
        ),
        edges = listOf(edge),
        layout = GraphLayoutEngine.layout(
            GraphSlice(
                root = root,
                steps = listOf(GraphStep(root, 0), GraphStep(org, 1)),
                relationships = emptyList(),
                truncated = false,
            ),
        ),
        profile = GraphProfileUi(
            nodeId = root.id,
            label = "Invoice",
            type = GraphNodeType.DOCUMENT,
            documents = listOf("d1" to "Invoice"),
            relatedEntities = listOf(GraphNodeUi(org.id, "Acme", GraphNodeType.ORGANIZATION)),
            relatedDocuments = listOf(
                RelatedDocumentUi("d2", "Contract", 2, "ISSUED_BY > REFERENCES", false),
            ),
        ),
        showList = showList,
        isLoading = false,
    )

    private fun actions(onType: (GraphNodeType) -> Unit = {}) = GraphActions(
        expand = {},
        collapse = {},
        reset = {},
        selectNode = {},
        selectEdge = {},
        dismissSelection = {},
        toggleList = {},
        toggleNodeType = onType,
        toggleRelationshipType = {},
        clearFilters = {},
        openDocument = {},
        openEvent = {},
        openEntity = {},
        confirmEdge = {},
        rejectEdge = {},
        deleteEdge = {},
        createRelationship = { _, _ -> },
        merge = {},
        undoMerge = {},
        consumeMessage = {},
    )

    @Test
    fun `the accessible list names both ends of a relationship and its evidence`() {
        compose.setContent { KeepsakeTheme { GraphScreen(state(), actions()) } }

        compose.onNodeWithTag(GRAPH_LIST)
            .performScrollToNode(hasText("Invoice issued by Acme", substring = true))
        compose.onNodeWithText("Invoice issued by Acme", substring = true).assertExists()
        compose.onNodeWithText("Confident: Acme Corp", substring = true).assertExists()
    }

    @Test
    fun `filters and node expansion are reachable`() {
        var toggled: GraphNodeType? = null
        compose.setContent { KeepsakeTheme { GraphScreen(state(), actions { toggled = it }) } }

        compose.onNodeWithTag(GRAPH_LIST)
            .performScrollToNode(hasText("document", substring = true))
        compose.onNodeWithText("organization").performClick()

        assertEquals(GraphNodeType.ORGANIZATION, toggled)
    }

    @Test
    fun `the canvas renders the bounded graph`() {
        compose.setContent { KeepsakeTheme { GraphScreen(state(showList = false), actions()) } }

        compose.onNodeWithTag(GRAPH_LIST)
            .performScrollToNode(hasTestTag(GRAPH_CANVAS))
        compose.onNodeWithTag(GRAPH_CANVAS).assertExists()
    }

    @Test
    fun `an empty graph explains what to do next`() {
        compose.setContent {
            KeepsakeTheme {
                GraphScreen(state().copy(nodes = emptyList(), edges = emptyList(), isLoading = false), actions())
            }
        }

        compose.onNodeWithTag(GRAPH_EMPTY).assertExists()
        compose.onNodeWithText("No connections yet").assertExists()
    }

    @Test
    fun `an error state offers a retry`() {
        compose.setContent {
            KeepsakeTheme {
                GraphScreen(state().copy(errorMessage = "The database is unavailable"), actions())
            }
        }

        compose.onNodeWithTag(GRAPH_LIST).performScrollToNode(hasTestTag(GRAPH_ERROR))
        compose.onNodeWithTag(GRAPH_ERROR).assertExists()
        compose.onNodeWithText("The graph could not be read").assertExists()
    }

    @Test
    fun `a profile lists its documents and an explained related document`() {
        compose.setContent { KeepsakeTheme { GraphScreen(state(), actions()) } }

        compose.onNodeWithTag(GRAPH_LIST)
            .performScrollToNode(hasText("ISSUED_BY > REFERENCES", substring = true))
        compose.onNodeWithText("ISSUED_BY > REFERENCES", substring = true).assertExists()
    }

    @Test
    fun `a node dialog shows its aliases and opens the record`() {
        var opened: String? = null
        val selected = GraphProfileUi(
            nodeId = org.id,
            label = "Acme",
            type = GraphNodeType.ORGANIZATION,
            aliases = listOf("Acme Corp"),
            relationships = listOf(edge),
            documents = listOf("d1" to "Invoice"),
        )
        compose.setContent {
            KeepsakeTheme {
                GraphScreen(
                    state().copy(selected = selected),
                    actions().copy(openEntity = { opened = it }),
                )
            }
        }

        compose.onNodeWithText("Aliases: Acme Corp").assertExists()
        compose.onNodeWithText("1 relationships, 1 documents").assertExists()
        compose.onNodeWithText("Explore this record").performClick()

        assertEquals(org.id, opened)
    }

    @Test
    fun `an edge dialog shows confidence and can reject the edge`() {
        var rejected: String? = null
        compose.setContent {
            KeepsakeTheme {
                GraphScreen(
                    state().copy(selectedEdge = edge),
                    actions().copy(rejectEdge = { rejected = it }),
                )
            }
        }

        compose.onNodeWithText("Confidence: 90 percent").assertExists()
        compose.onNodeWithText("Extracted from a document").assertExists()
        compose.onNodeWithText("Reject").performClick()

        assertEquals("r1", rejected)
    }

    @Test
    fun `the create dialog writes the chosen target`() {
        var created: Pair<String, GraphRelationshipType>? = null
        compose.setContent {
            KeepsakeTheme {
                GraphScreen(
                    state(),
                    actions().copy(createRelationship = { id, type -> created = id to type }),
                )
            }
        }

        compose.onNodeWithTag(GRAPH_LIST).performScrollToNode(hasText("Add relationship"))
        compose.onNodeWithText("Add relationship").performClick()
        compose.onNodeWithText("From Invoice").assertExists()
        compose.onNodeWithText("Create").performClick()

        assertEquals(org.id to GraphRelationshipType.RELATED_TO, created)
    }
}
