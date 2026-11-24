package com.keepsake.domain.graph

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class GraphTraversalTest {

    private val nodes = listOf(
        node(GraphNodeIds.document("d1"), GraphNodeType.DOCUMENT, "Lease", NodeSource.DOCUMENT),
        node("ent_org", GraphNodeType.ORGANIZATION, "Acme", NodeSource.ENTITY),
        node("ent_person", GraphNodeType.PERSON, "Ada", NodeSource.ENTITY),
        node("ent_asset", GraphNodeType.ASSET, "Laptop", NodeSource.ENTITY),
        node("ent_loc", GraphNodeType.LOCATION, "Berlin", NodeSource.ENTITY),
    )
    private val edges = listOf(
        edge("r1", GraphNodeIds.document("d1"), "ent_org", GraphRelationshipType.ISSUED_BY),
        edge("r2", GraphNodeIds.document("d1"), "ent_person", GraphRelationshipType.ISSUED_TO),
        edge("r3", "ent_asset", "ent_person", GraphRelationshipType.OWNED_BY),
        edge("r4", "ent_asset", "ent_person", GraphRelationshipType.OWNED_BY, provenance = RelationshipProvenance.USER),
        edge("r5", "ent_org", "ent_loc", GraphRelationshipType.LOCATED_AT),
        edge("r6", "ent_person", "ent_person", GraphRelationshipType.RELATED_TO),
        edge("r7", "ent_asset", "ent_org", GraphRelationshipType.PURCHASED_FROM),
    )
    private val graph = FakeNeighborhood(nodes, edges)
    private val traversal = GraphTraversal(graph)

    @Test
    fun `a profile slice contains only direct neighbours`() = runBlocking {
        val slice = traversal.explore(GraphNodeIds.document("d1"), GraphLimits.Profile)!!

        assertEquals(setOf("document:d1", "ent_org", "ent_person"), slice.nodeIds)
        assertEquals(listOf("r1", "r2"), slice.relationships.map { it.id })
        assertEquals(listOf(0, 1, 1), slice.steps.map { it.depth })
        assertFalse(slice.truncated)
    }

    @Test
    fun `depth two reaches a neighbour of a neighbour`() = runBlocking {
        val slice = traversal.explore(
            GraphNodeIds.document("d1"),
            GraphLimits(maxDepth = 2, maxNodes = 20, maxEdges = 20),
        )!!

        assertEquals(2, slice.steps.first { it.node.id == "ent_loc" }.depth)
    }

    @Test
    fun `cycles and self references terminate and are kept once`() = runBlocking {
        val slice = traversal.explore(
            "ent_asset",
            GraphLimits(maxDepth = 4, maxNodes = 30, maxEdges = 30),
        )!!

        assertEquals(1, slice.relationships.count { it.id == "r3" })
        assertEquals(1, slice.relationships.count { it.id == "r6" })
        assertEquals(1, slice.relationships.count { it.id == "r7" })
        assertEquals(
            setOf("ent_asset", "ent_person", "ent_org", "ent_loc", "document:d1"),
            slice.nodeIds,
        )
    }

    @Test
    fun `direction selects incoming or outgoing edges`() = runBlocking {
        val outgoing = traversal.explore(
            "ent_org",
            GraphLimits(maxDepth = 1, maxNodes = 20, maxEdges = 20),
            GraphDirection.OUTGOING,
        )!!
        val incoming = traversal.explore(
            "ent_org",
            GraphLimits(maxDepth = 1, maxNodes = 20, maxEdges = 20),
            GraphDirection.INCOMING,
        )!!

        assertEquals(listOf("r5"), outgoing.relationships.map { it.id })
        assertEquals(setOf("r1", "r7"), incoming.relationships.map { it.id }.toSet())
    }

    @Test
    fun `a relationship filter limits the walk`() = runBlocking {
        val slice = traversal.explore(
            "ent_asset",
            GraphLimits(maxDepth = 2, maxNodes = 30, maxEdges = 30),
            types = setOf(GraphRelationshipType.PURCHASED_FROM),
        )!!

        assertEquals(setOf("ent_asset", "ent_org"), slice.nodeIds)
        assertEquals(listOf("r7"), slice.relationships.map { it.id })
    }

    @Test
    fun `a missing root yields no slice`() = runBlocking {
        assertNull(traversal.explore("missing"))
    }

    @Test
    fun `the node limit truncates instead of walking the archive`() = runBlocking {
        val slice = traversal.explore(
            "ent_asset",
            GraphLimits(maxDepth = 3, maxNodes = 2, maxEdges = 10),
        )!!

        assertTrue(slice.truncated)
        assertEquals(2, slice.steps.size)
    }

    @Test
    fun `shortest path explains every hop`() = runBlocking {
        val path = traversal.shortestPath(GraphNodeIds.document("d1"), "ent_loc")!!

        assertEquals(listOf("r1", "r5"), path.relationships.map { it.id })
        assertEquals(listOf("document:d1", "ent_org", "ent_loc"), path.nodes.map { it.id })
        assertEquals(2, path.length)
        assertNull(traversal.shortestPath(GraphNodeIds.document("d1"), "missing"))
        assertNull(traversal.shortestPath(GraphNodeIds.document("d1"), "ent_loc", GraphLimits(maxDepth = 1, maxNodes = 10, maxEdges = 10)))
    }

    @Test
    fun `the same graph always orders the same way`() = runBlocking {
        val first = traversal.explore(GraphNodeIds.document("d1"), GraphLimits.Profile)!!
        val second = graph.reversed().let { GraphTraversal(it).explore(GraphNodeIds.document("d1"), GraphLimits.Profile) }!!

        assertEquals(first.relationships.map { it.id }, second.relationships.map { it.id })
        assertEquals(first.nodeIds.toList(), second.nodeIds.toList())
    }

    private fun node(
        id: String,
        type: GraphNodeType,
        name: String,
        source: NodeSource,
    ) = GraphNode(id, type, name, createdAt = 1L, updatedAt = 1L, source = source)

    private fun edge(
        id: String,
        from: String,
        to: String,
        type: GraphRelationshipType,
        provenance: RelationshipProvenance = RelationshipProvenance.MACHINE,
    ) = GraphRelationship(
        id = id,
        sourceNodeId = from,
        sourceNodeType = graphType(from),
        targetNodeId = to,
        targetNodeType = graphType(to),
        type = type,
        provenance = provenance,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun graphType(id: String): GraphNodeType =
        GraphNodeIds.typeOf(id) ?: nodes.first { it.id == id }.type

}

private class FakeNeighborhood(
    private val nodes: List<GraphNode>,
    private val edges: List<GraphRelationship>,
) : GraphNeighborhood {
    private val byId = nodes.associateBy { it.id }

    override suspend fun node(nodeId: String): GraphNode? = byId[nodeId]

    override suspend fun edgesAround(nodeIds: Set<String>): List<GraphRelationship> =
        edges.filter { it.sourceNodeId in nodeIds || it.targetNodeId in nodeIds }
            .sortedWith(compareBy({ it.type.name }, { it.sourceNodeId }, { it.targetNodeId }, { it.id }))

    fun reversed(): FakeNeighborhood = FakeNeighborhood(nodes.reversed(), edges.reversed())
}
