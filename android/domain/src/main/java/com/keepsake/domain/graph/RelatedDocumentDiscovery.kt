package com.keepsake.domain.graph

/**
 * Finds documents connected to a node, directly or through a bounded number of hops. Each
 * result carries the ordered edges that connect it, so the screen can explain why two
 * documents are related instead of presenting a similarity score as a fact.
 */
class RelatedDocumentDiscovery(private val neighborhood: GraphNeighborhood) {

    suspend fun find(
        nodeId: String,
        limits: GraphLimits = GraphLimits.Explorer,
        types: Set<GraphRelationshipType> = emptySet(),
    ): List<RelatedDocument>? {
        val traversal = GraphTraversal(neighborhood)
        val slice = traversal.explore(nodeId, limits, GraphDirection.BOTH, types) ?: return null
        val results = mutableListOf<RelatedDocument>()
        for (step in slice.steps) {
            if (step.node.type != GraphNodeType.DOCUMENT || step.node.id == nodeId) continue
            val path = traversal.shortestPath(nodeId, step.node.id, limits, types) ?: continue
            results += RelatedDocument(
                documentId = GraphNodeIds.rawId(step.node.id),
                title = step.node.displayName,
                depth = path.length,
                path = path.relationships,
                strength = path.relationships.minOf { it.confidence },
            )
        }
        return results.sortedWith(compareBy({ it.depth }, { -it.strength }, { it.title }))
    }
}
