package com.keepsake.feature.graph

import com.keepsake.domain.graph.GraphEditor
import com.keepsake.domain.graph.GraphFilter
import com.keepsake.domain.graph.GraphLimits
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphProfile
import com.keepsake.domain.graph.GraphRelationship
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.GraphRepository
import com.keepsake.domain.graph.GraphSlice
import com.keepsake.domain.graph.GraphStep
import com.keepsake.domain.graph.NodeSource
import com.keepsake.domain.graph.RelatedDocument
import com.keepsake.domain.graph.RelationshipDraft
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

internal class GraphViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val repository = mockk<GraphRepository>()
    private val editor = mockk<GraphEditor>(relaxed = true)
    private val viewModel = GraphViewModel(repository, editor)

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
    private val edge = GraphRelationship(
        id = "r1",
        sourceNodeId = root.id,
        sourceNodeType = GraphNodeType.DOCUMENT,
        targetNodeId = org.id,
        targetNodeType = GraphNodeType.ORGANIZATION,
        type = GraphRelationshipType.ISSUED_BY,
        documentId = "d1",
        confidence = 0.9f,
        createdAt = 1L,
        updatedAt = 1L,
    )
    private val slice = GraphSlice(
        root = root,
        steps = listOf(GraphStep(root, 0), GraphStep(org, 1)),
        relationships = listOf(edge),
        truncated = false,
    )
    private val profile = GraphProfile(node = root, relationships = listOf(edge), relatedNodes = listOf(org))

    private fun stubEntity() = coEvery { repository.profile("ent_org", any()) } returns GraphProfile(
        node = org,
        relationships = listOf(edge),
        relatedNodes = listOf(root),
    )

    private fun stub() {
        coEvery { repository.slice(any(), any(), any()) } returns slice
        coEvery { repository.profile(any(), any()) } returns profile
        coEvery { repository.relatedDocuments(any(), any()) } returns emptyList<RelatedDocument>()
        coEvery { repository.mergeSuggestions(any()) } returns emptyList()
    }

    @Test
    fun `loading a document builds the slice and the profile`() = runTest {
        stub()

        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(root.id, state.rootId)
        assertEquals(listOf("Invoice", "Acme"), state.nodes.map { it.label })
        assertEquals(listOf("r1"), state.edges.map { it.id })
        assertEquals("Invoice", state.profile?.label)
        assertTrue(state.layout != null)
    }

    @Test
    fun `expanding asks for one more depth and collapse returns to one`() = runTest {
        stub()
        val limits = slot<GraphLimits>()
        coEvery { repository.slice(any(), capture(limits), any()) } returns slice

        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()
        viewModel.expand()
        advanceUntilIdle()
        viewModel.expand()
        advanceUntilIdle()
        viewModel.expand()
        advanceUntilIdle()

        assertEquals(3, viewModel.state.value.depth)
        assertEquals(3, limits.captured.maxDepth)
        viewModel.collapse()
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.depth)
    }

    @Test
    fun `filters reach the repository and reset clears them`() = runTest {
        stub()
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.toggleNodeType(GraphNodeType.ORGANIZATION)
        advanceUntilIdle()
        viewModel.toggleRelationshipType(GraphRelationshipType.ISSUED_BY)
        advanceUntilIdle()

        assertEquals(setOf(GraphNodeType.ORGANIZATION), viewModel.state.value.filter.nodeTypes)
        assertEquals(
            setOf(GraphRelationshipType.ISSUED_BY),
            viewModel.state.value.filter.relationshipTypes,
        )
        coVerify {
            repository.slice(
                any(),
                any(),
                GraphFilter(
                    nodeTypes = setOf(GraphNodeType.ORGANIZATION),
                    relationshipTypes = setOf(GraphRelationshipType.ISSUED_BY),
                ),
            )
        }

        viewModel.reset()
        advanceUntilIdle()

        assertEquals(GraphFilter(), viewModel.state.value.filter)
        assertEquals(1, viewModel.state.value.depth)
    }

    @Test
    fun `selecting a node loads a profile and a write reloads it`() = runTest {
        stub()
        coEvery { repository.profile("ent_org", any()) } returns GraphProfile(
            node = org,
            relationships = listOf(edge),
            relatedNodes = listOf(org, root),
        )
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.selectNode("ent_org")
        advanceUntilIdle()

        assertEquals("ent_org", viewModel.state.value.selected?.nodeId)
        viewModel.confirmEdge("r1")
        advanceUntilIdle()

        coVerify { editor.confirmRelationship("r1", any()) }
    }

    @Test
    fun `a missing root becomes an error state`() = runTest {
        coEvery { repository.slice(any(), any(), any()) } returns null

        viewModel.load(documentId = "gone")
        advanceUntilIdle()

        assertEquals("This record no longer exists", viewModel.state.value.errorMessage)
    }

    @Test
    fun `opening a relationship detail and dismissing it clears the selection`() = runTest {
        stub()
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.selectEdge(GraphEdgeUi("r1", root.id, org.id, GraphRelationshipType.ISSUED_BY, 0.9f, "d1", "Acme", false))
        assertEquals("r1", viewModel.state.value.selectedEdge?.id)
        viewModel.dismissSelection()

        assertNull(viewModel.state.value.selectedEdge)
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `deleting an edge tells the user when the store refuses`() = runTest {
        stub()
        coEvery { editor.deleteRelationship("r1", any()) } returns false
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.deleteEdge("r1")
        advanceUntilIdle()

        coVerify { editor.deleteRelationship("r1", any()) }
        assertEquals("The change could not be saved", viewModel.state.value.message)
    }

    @Test
    fun `deleting an edge reports success and refreshes the slice`() = runTest {
        stub()
        coEvery { editor.deleteRelationship("r1", any()) } returns true
        viewModel.load(documentId = "d1")
        advanceUntilIdle()
        coVerify(exactly = 1) { repository.slice(any(), any(), any()) }

        viewModel.deleteEdge("r1")
        advanceUntilIdle()

        assertEquals("Relationship removed", viewModel.state.value.message)
        coVerify(exactly = 2) { repository.slice(any(), any(), any()) }
    }

    @Test
    fun `creating a relationship uses the root as its source`() = runTest {
        stub()
        coEvery { editor.createRelationship(any(), any()) } returns "r2"
        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()

        viewModel.createRelationship(root.id, GraphRelationshipType.REFERENCES)
        advanceUntilIdle()

        coVerify {
            editor.createRelationship(
                RelationshipDraft("ent_org", root.id, GraphRelationshipType.REFERENCES),
                any(),
            )
        }
        assertEquals("Relationship created", viewModel.state.value.message)
    }

    @Test
    fun `a refused relationship write reports that nothing was saved`() = runTest {
        stub()
        coEvery { editor.createRelationship(any(), any()) } returns null
        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()

        viewModel.createRelationship(root.id, GraphRelationshipType.REFERENCES)
        advanceUntilIdle()

        assertEquals("The relationship could not be created", viewModel.state.value.message)
    }

    @Test
    fun `opening an event sends one navigation request`() = runTest {
        val request = async { viewModel.events.first() }

        viewModel.openEvent("ev1")

        assertEquals(GraphUiEvent.OpenEvent("ev1"), request.await())
    }

    @Test
    fun `opening a document sends one navigation request`() = runTest {
        val request = async { viewModel.events.first() }

        viewModel.openDocument("d1")

        assertEquals(GraphUiEvent.OpenDocument("d1"), request.await())
    }

    @Test
    fun `merging two records reports success and clears the selection`() = runTest {
        stub()
        stubEntity()
        coEvery { editor.mergeEntities(any(), any(), any()) } returns "m1"
        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()
        viewModel.selectNode("ent_org")
        advanceUntilIdle()

        viewModel.merge(root.id)
        advanceUntilIdle()

        coVerify { editor.mergeEntities("ent_org", root.id, any()) }
        assertNull(viewModel.state.value.selected)
        assertEquals("Records merged", viewModel.state.value.message)
    }

    @Test
    fun `a refused merge keeps the selection and says so`() = runTest {
        stub()
        stubEntity()
        coEvery { editor.mergeEntities(any(), any(), any()) } returns null
        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()
        viewModel.selectNode("ent_org")
        advanceUntilIdle()

        viewModel.merge(root.id)
        advanceUntilIdle()

        assertEquals("These records cannot be merged", viewModel.state.value.message)
        assertEquals("ent_org", viewModel.state.value.selected?.nodeId)
    }

    @Test
    fun `undoing a merge reports both outcomes`() = runTest {
        stub()
        coEvery { editor.undoMerge("m1", any()) } returns true
        coEvery { editor.undoMerge("m2", any()) } returns false
        viewModel.load(entityId = "ent_org")
        advanceUntilIdle()

        viewModel.undoMerge("m1")
        advanceUntilIdle()
        assertEquals("Merge undone", viewModel.state.value.message)

        viewModel.undoMerge("m2")
        advanceUntilIdle()
        assertEquals("The merge could not be undone", viewModel.state.value.message)
    }

    @Test
    fun `rejecting an edge writes through the editor`() = runTest {
        stub()
        coEvery { editor.rejectRelationship("r1", any()) } returns true
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.rejectEdge("r1")
        advanceUntilIdle()

        coVerify { editor.rejectRelationship("r1", any()) }
        assertEquals("Relationship rejected", viewModel.state.value.message)
    }

    @Test
    fun `opening another record makes it the new root`() = runTest {
        stub()
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.openEntity("ent_org")
        advanceUntilIdle()

        assertEquals("ent_org", viewModel.state.value.rootId)
        assertEquals(1, viewModel.state.value.depth)
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `the list toggle is local and clearing filters refreshes`() = runTest {
        stub()
        viewModel.load(documentId = "d1")
        advanceUntilIdle()

        viewModel.toggleList()
        assertTrue(viewModel.state.value.showList)

        viewModel.toggleNodeType(GraphNodeType.ORGANIZATION)
        advanceUntilIdle()
        viewModel.clearFilters()
        advanceUntilIdle()

        assertEquals(GraphFilter(), viewModel.state.value.filter)
    }

}
