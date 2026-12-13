package com.keepsake.feature.graph

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphProfile
import com.keepsake.domain.graph.GraphRepository
import com.keepsake.domain.graph.GraphSlice
import com.keepsake.domain.graph.GraphStep
import com.keepsake.domain.graph.NodeSource
import com.keepsake.domain.graph.RelatedDocument
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphEntryTest {
    @get:Rule
    val compose = createComposeRule()

    private val repository = mockk<GraphRepository>()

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

    private fun viewModel(): GraphViewModel {
        coEvery { repository.slice(any(), any(), any()) } returns GraphSlice(
            root = root,
            steps = listOf(GraphStep(root, 0), GraphStep(org, 1)),
            relationships = emptyList(),
            truncated = false,
        )
        coEvery { repository.profile(any(), any()) } returns GraphProfile(node = root)
        coEvery { repository.relatedDocuments(any(), any()) } returns emptyList<RelatedDocument>()
        coEvery { repository.mergeSuggestions(any()) } returns emptyList()
        return GraphViewModel(repository, mockk(relaxed = true))
    }

    @Test
    fun `it loads the asked root and shows the canvas`() {
        val model = viewModel()
        compose.setContent {
            KeepsakeTheme {
                GraphEntry(onOpenDocument = {}, documentId = "d1", viewModel = model)
            }
        }

        compose.waitUntil(5_000) { model.state.value.nodes.size == 2 }
        compose.onNodeWithTag(GRAPH_CANVAS).assertExists()
    }

    @Test
    fun `it loads an entity root`() {
        val model = viewModel()
        compose.setContent {
            KeepsakeTheme {
                GraphEntry(onOpenDocument = {}, entityId = "ent_org", viewModel = model)
            }
        }

        compose.waitUntil(5_000) { model.state.value.rootId == "ent_org" }
        compose.onNodeWithTag(GRAPH_CANVAS).assertExists()
    }

    @Test
    fun `it forwards document and event openings`() {
        val model = viewModel()
        var openedDocument: String? = null
        var openedEvent: String? = null
        compose.setContent {
            KeepsakeTheme {
                GraphEntry(
                    onOpenDocument = { openedDocument = it },
                    onOpenEvent = { openedEvent = it },
                    documentId = "d1",
                    viewModel = model,
                )
            }
        }
        compose.waitUntil(5_000) { model.state.value.nodes.size == 2 }

        compose.runOnIdle { model.openDocument("d2") }
        compose.waitUntil(5_000) { openedDocument == "d2" }
        compose.runOnIdle { model.openEvent("e1") }
        compose.waitUntil(5_000) { openedEvent == "e1" }

        assertEquals("d2", openedDocument)
        assertEquals("e1", openedEvent)
    }
}
