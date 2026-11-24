package com.keepsake.domain.graph

/** Hard stops for one traversal, so no query can walk the whole archive. */
data class GraphLimits(
    val maxDepth: Int = 2,
    val maxNodes: Int = 60,
    val maxEdges: Int = 120,
    val maxFanOut: Int = 40,
) {
    init {
        require(maxDepth in 0..6) { "depth must be between 0 and 6" }
        require(maxNodes in 1..500) { "nodes must be between 1 and 500" }
        require(maxEdges in 1..1_000) { "edges must be between 1 and 1000" }
        require(maxFanOut in 1..200) { "fan out must be between 1 and 200" }
    }

    companion object {
        /** A profile shows its direct neighbours only. */
        val Profile = GraphLimits(maxDepth = 1, maxNodes = 80, maxEdges = 160, maxFanOut = 40)

        /** The explorer expands a few hops, never the full graph. */
        val Explorer = GraphLimits(maxDepth = 3, maxNodes = 150, maxEdges = 400, maxFanOut = 25)
    }
}

/** Which side of an edge may be followed from the node being explored. */
enum class GraphDirection {
    OUTGOING,
    INCOMING,
    BOTH,
    ;

    fun allows(edge: GraphRelationship, from: String): Boolean = when (this) {
        OUTGOING -> edge.sourceNodeId == from
        INCOMING -> edge.targetNodeId == from
        BOTH -> edge.touches(from)
    }
}

/** The node and edge reads a traversal needs. The implementation is backed by SQL. */
interface GraphNeighborhood {
    suspend fun node(nodeId: String): GraphNode?

    /** Loads only the edges attached to [nodeIds], ordered deterministically. */
    suspend fun edgesAround(nodeIds: Set<String>): List<GraphRelationship>
}

/** One explored node with the depth it was reached at, so the view can lay it out. */
data class GraphStep(val node: GraphNode, val depth: Int)

/** A bounded, cycle safe slice of the graph rooted at one node. */
data class GraphSlice(
    val root: GraphNode,
    val steps: List<GraphStep>,
    val relationships: List<GraphRelationship>,
    val truncated: Boolean,
) {
    val nodes: List<GraphNode> get() = steps.map { it.node }
    val nodeIds: Set<String> get() = steps.map { it.node.id }.toSet()
}

/** One shortest path, with the edges that justify every hop. */
data class GraphPath(
    val from: GraphNode,
    val to: GraphNode,
    val nodes: List<GraphNode>,
    val relationships: List<GraphRelationship>,
) {
    val length: Int get() = relationships.size
}

/**
 * Breadth first traversal over [GraphNeighborhood]. Each level is fetched in one call,
 * visited nodes and edge ids are tracked so a cycle or a self reference terminates, and
 * every collection is sorted before it is used, so the same graph always produces the
 * same slice.
 */
class GraphTraversal(private val graph: GraphNeighborhood) {

    suspend fun explore(
        rootId: String,
        limits: GraphLimits = GraphLimits.Profile,
        direction: GraphDirection = GraphDirection.BOTH,
        types: Set<GraphRelationshipType> = emptySet(),
    ): GraphSlice? {
        val root = graph.node(rootId) ?: return null
        val steps = linkedMapOf(root.id to GraphStep(root, 0))
        val edges = sortedMapOf<String, GraphRelationship>()
        var frontier = listOf(root.id)
        var truncated = false

        for (depth in 1..limits.maxDepth) {
            if (frontier.isEmpty() || steps.size >= limits.maxNodes) break
            val found = graph.edgesAround(frontier.toSet())
                .asSequence()
                .filter { edge -> !edge.isRejected }
                .filter { edge -> types.isEmpty() || edge.type in types }
                .filter { edge -> direction.allows(edge, nodeOnFrontier(edge, frontier)) }
                .sortedWith(edgeOrder)
                .toList()
            val next = mutableListOf<String>()
            for (edge in found) {
                if (steps.size >= limits.maxNodes || edges.size >= limits.maxEdges) {
                    truncated = true
                    break
                }
                val from = neighbourId(edge, frontier) ?: continue
                val to = edge.otherEnd(from) ?: continue
                if (to !in steps) {
                    val node = graph.node(to) ?: continue
                    if (steps.size >= limits.maxNodes) {
                        truncated = true
                        break
                    }
                    steps[to] = GraphStep(node, depth)
                    next += to
                }
                edges.putIfAbsent(edge.id, edge)
            }
            frontier = next.sorted()
        }

        return GraphSlice(
            root = root,
            steps = steps.values.sortedWith(compareBy({ it.depth }, { it.node.type }, { it.node.id })),
            relationships = edges.values.sortedWith(edgeOrder),
            truncated = truncated,
        )
    }

    /** Shortest path by hop count, or null when [toId] is not reachable within limits. */
    suspend fun shortestPath(
        fromId: String,
        toId: String,
        limits: GraphLimits = GraphLimits.Explorer,
        types: Set<GraphRelationshipType> = emptySet(),
    ): GraphPath? {
        val from = graph.node(fromId) ?: return null
        if (fromId == toId) return GraphPath(from, from, listOf(from), emptyList())
        val parent = linkedMapOf<String, Pair<String, GraphRelationship>>()
        val seen = mutableSetOf(fromId)
        var frontier = listOf(fromId)

        for (depth in 1..limits.maxDepth) {
            if (frontier.isEmpty() || seen.size >= limits.maxNodes) break
            val edges = graph.edgesAround(frontier.toSet())
                .filter { edge -> !edge.isRejected }
                .filter { edge -> types.isEmpty() || edge.type in types }
                .sortedWith(edgeOrder)
            val next = mutableListOf<String>()
            for (edge in edges) {
                val side = frontier.sorted().firstOrNull { edge.touches(it) } ?: continue
                val to = edge.otherEnd(side) ?: continue
                if (!seen.add(to)) continue
                parent[to] = side to edge
                if (to == toId) return buildPath(from, toId, parent).let { path ->
                    if (path == null) null else path.copy(to = graph.node(toId) ?: path.to)
                }
                next += to
                if (seen.size >= limits.maxNodes) break
            }
            frontier = next.sorted()
        }
        return null
    }

    private suspend fun buildPath(
        from: GraphNode,
        toId: String,
        parent: Map<String, Pair<String, GraphRelationship>>,
    ): GraphPath? {
        val to = graph.node(toId) ?: return null
        val nodes = mutableListOf(to)
        val edges = mutableListOf<GraphRelationship>()
        var cursor = toId
        while (cursor != from.id) {
            val (previous, edge) = parent[cursor] ?: return null
            edges += edge
            nodes += graph.node(previous) ?: return null
            cursor = previous
        }
        return GraphPath(
            from = from,
            to = to,
            nodes = nodes.reversed(),
            relationships = edges.reversed(),
        )
    }

    private fun nodeOnFrontier(edge: GraphRelationship, frontier: List<String>): String =
        frontier.firstOrNull { edge.touches(it) } ?: edge.sourceNodeId

    private fun neighbourId(edge: GraphRelationship, frontier: List<String>): String? =
        frontier.firstOrNull { edge.touches(it) }

    private companion object {
        val edgeOrder = compareBy<GraphRelationship>(
            { it.type.name },
            { it.sourceNodeId },
            { it.targetNodeId },
            { it.id },
        )
    }
}
