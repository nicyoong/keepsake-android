package com.keepsake.domain.graph

import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class GraphProfileTest {

    @Test
    fun `a profile separates incoming and outgoing edges and lists its documents`() {
        val person = node("ent_person", GraphNodeType.PERSON, "Ada", NodeSource.ENTITY)
        val org = node("ent_org", GraphNodeType.ORGANIZATION, "Acme", NodeSource.ENTITY)
        val document = node("document:d1", GraphNodeType.DOCUMENT, "Lease", NodeSource.DOCUMENT)
        val incoming = edge(
            "r1",
            "document:d1",
            "ent_person",
            GraphRelationshipType.ISSUED_TO,
            documentId = "d1",
        )
        val outgoing = edge("r2", "ent_person", "ent_org", GraphRelationshipType.EMPLOYED_BY)

        val profile = GraphProfileBuilder.build(
            node = person,
            relationships = listOf(outgoing, incoming),
            relatedNodes = listOf(person, org, document),
            aliases = listOf(
                EntityAlias("Ada L", "ada l", "USER"),
                EntityAlias("A. Lovelace", "a. lovelace", "DOCUMENT"),
            ),
            events = listOf(
                GraphEventRef("e2", "Renewal", LocalDate.of(2026, 3, 1), "POLICY_RENEWAL"),
                GraphEventRef("e1", "Effective", LocalDate.of(2026, 1, 1), "CONTRACT_EFFECTIVE"),
            ),
        )

        assertEquals(listOf("r1"), profile.incoming.map { it.id })
        assertEquals(listOf("r2"), profile.outgoing.map { it.id })
        assertEquals(listOf("A. Lovelace", "Ada L"), profile.aliases.map { it.alias })
        assertEquals(listOf("e1", "e2"), profile.events.map { it.id })
        assertEquals(listOf("d1"), profile.documents.map { it.id })
        assertEquals("Lease", profile.documents.single().title)
        assertEquals(listOf("document:d1", "ent_org"), profile.relatedNodes.map { it.id })
        assertFalse(profile.truncated)
    }

    @Test
    fun `a profile with no rows is still a valid identity`() {
        val node = node("ent_person", GraphNodeType.PERSON, "Ada", NodeSource.ENTITY)

        val profile = GraphProfileBuilder.build(node, emptyList(), emptyList())

        assertTrue(profile.relationships.isEmpty())
        assertTrue(profile.documents.isEmpty())
        assertTrue(profile.relatedNodes.isEmpty())
    }

    @Test
    fun `related documents are direct and indirect with an explanatory path`() = runBlocking {
        val graph = DiscoveryGraph(
            nodes = listOf(
                node("document:d1", GraphNodeType.DOCUMENT, "Invoice", NodeSource.DOCUMENT),
                node("ent_org", GraphNodeType.ORGANIZATION, "Acme", NodeSource.ENTITY),
                node("document:d2", GraphNodeType.DOCUMENT, "Contract", NodeSource.DOCUMENT),
                node("document:d3", GraphNodeType.DOCUMENT, "Warranty", NodeSource.DOCUMENT),
            ),
            edges = listOf(
                edge("r1", "document:d1", "ent_org", GraphRelationshipType.ISSUED_BY, 0.9f),
                edge("r2", "document:d2", "ent_org", GraphRelationshipType.REFERENCES, 0.8f),
                edge("r3", "document:d1", "document:d3", GraphRelationshipType.RELATED_TO, 0.3f),
            ),
        )

        val results = RelatedDocumentDiscovery(graph).find("document:d1")!!

        assertEquals(listOf("d3", "d2"), results.map { it.documentId })
        assertEquals(1, results.first { it.documentId == "d3" }.depth)
        assertTrue(results.first { it.documentId == "d3" }.isWeak)
        val indirect = results.first { it.documentId == "d2" }
        assertEquals(2, indirect.depth)
        assertEquals("ISSUED_BY > REFERENCES", indirect.pathLabel)
        assertFalse(indirect.isWeak)
    }

    @Test
    fun `a missing document node is not reported as related`() = runBlocking {
        val graph = DiscoveryGraph(
            nodes = listOf(
                node("ent_person", GraphNodeType.PERSON, "Ada", NodeSource.ENTITY),
                node("document:d1", GraphNodeType.DOCUMENT, "Invoice", NodeSource.DOCUMENT),
            ),
            edges = listOf(
                edge("r1", "ent_person", "document:d1", GraphRelationshipType.ISSUED_TO),
                edge("r2", "ent_person", "document:gone", GraphRelationshipType.RELATED_TO),
            ),
        )

        val results = RelatedDocumentDiscovery(graph).find("ent_person")!!

        assertEquals(listOf("d1"), results.map { it.documentId })
        assertNull(RelatedDocumentDiscovery(graph).find("missing"))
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
        confidence: Float = 0.8f,
        documentId: String? = null,
    ) = GraphRelationship(
        id = id,
        sourceNodeId = from,
        sourceNodeType = GraphNodeIds.typeOf(from) ?: GraphNodeType.PERSON,
        targetNodeId = to,
        targetNodeType = GraphNodeIds.typeOf(to) ?: GraphNodeType.PERSON,
        type = type,
        confidence = confidence,
        documentId = documentId,
        createdAt = 1L,
        updatedAt = 1L,
    )
}

private class DiscoveryGraph(
    private val nodes: List<GraphNode>,
    private val edges: List<GraphRelationship>,
) : GraphNeighborhood {
    private val byId = nodes.associateBy { it.id }

    override suspend fun node(nodeId: String): GraphNode? = byId[nodeId]

    override suspend fun edgesAround(nodeIds: Set<String>): List<GraphRelationship> =
        edges.filter { it.sourceNodeId in nodeIds || it.targetNodeId in nodeIds }
}
