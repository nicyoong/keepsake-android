package com.keepsake.core.database

import com.keepsake.domain.graph.EntityIdentity
import com.keepsake.domain.graph.EntityMergeSuggestion
import com.keepsake.domain.graph.EntityResolver
import com.keepsake.domain.graph.GraphDirection
import com.keepsake.domain.graph.GraphEventRef
import com.keepsake.domain.graph.GraphFilter
import com.keepsake.domain.graph.GraphIntegrityReport
import com.keepsake.domain.graph.GraphLimits
import com.keepsake.domain.graph.GraphNeighborhood
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphProfile
import com.keepsake.domain.graph.GraphProfileBuilder
import com.keepsake.domain.graph.GraphRelationship
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.GraphRepository
import com.keepsake.domain.graph.GraphSlice
import com.keepsake.domain.graph.GraphTraversal
import com.keepsake.domain.graph.NodeSource
import com.keepsake.domain.graph.RelatedDocument
import com.keepsake.domain.graph.RelatedDocumentDiscovery
import com.keepsake.domain.intelligence.ReviewStatus
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Reads the graph from Room. A node is resolved by its type, so a document title change or
 * an entity rename is reflected without rewriting edge rows. Bounded queries and the
 * traversal limits keep a profile request from loading the whole archive.
 */
class RoomGraphRepository @Inject constructor(
    private val relationships: GraphRelationshipDao,
    private val entities: EntityDao,
    private val documents: DocumentDao,
    private val events: EventDao,
    private val aliases: EntityAliasDao,
    private val merges: EntityMergeDao,
    private val links: DocumentEntityDao,
) : GraphRepository, GraphNeighborhood {

    override suspend fun node(nodeId: String): GraphNode? = when {
        GraphNodeIds.isDocument(nodeId) -> documents.byId(GraphNodeIds.rawId(nodeId))
            ?.takeIf { it.deletedAt == null }
            ?.toGraphNode()

        GraphNodeIds.isEvent(nodeId) -> events.byId(GraphNodeIds.rawId(nodeId))
            ?.takeIf { it.deletedAt == null }
            ?.toGraphNode()

        else -> entities.byId(nodeId)
            ?.takeIf { it.deletedAt == null }
            ?.toGraphNode(aliases.byEntity(nodeId))
    }

    override fun observeNode(nodeId: String): Flow<GraphNode?> = flow { emit(node(nodeId)) }

    override suspend fun relationships(
        nodeId: String,
        direction: GraphDirection,
        types: Set<GraphRelationshipType>,
        limit: Int,
    ): List<GraphRelationship> {
        require(limit in 1..GraphRepository.MAX_LIMIT) { "limit is out of range" }
        val rows = when (direction) {
            GraphDirection.OUTGOING -> relationships.outgoing(nodeId, limit)
            GraphDirection.INCOMING -> relationships.incoming(nodeId, limit)
            GraphDirection.BOTH -> relationships.around(nodeId, limit)
        }
        return rows.asSequence()
            .mapNotNull { it.toDomain() }
            .filter { !it.isRejected }
            .filter { types.isEmpty() || it.type in types }
            .take(limit)
            .toList()
    }

    override fun observeRelationships(nodeId: String, limit: Int): Flow<List<GraphRelationship>> =
        relationships.observeAround(nodeId, limit).map { rows ->
            rows.mapNotNull { it.toDomain() }.filter { !it.isRejected }.take(limit)
        }

    override suspend fun profile(nodeId: String, limits: GraphLimits): GraphProfile? {
        val node = node(nodeId) ?: return null
        val edges = relationships(nodeId, GraphDirection.BOTH, emptySet(), GraphRepository.MAX_LIMIT)
        val related = mutableListOf<GraphNode>()
        val seen = mutableSetOf<String>()
        for (edge in edges) {
            for (endpoint in listOf(edge.sourceNodeId, edge.targetNodeId)) {
                if (endpoint == nodeId || !seen.add(endpoint)) continue
                node(endpoint)?.let { related += it }
            }
        }
        val rows = merges.byTarget(nodeId)
        return GraphProfileBuilder.build(
            node = node,
            relationships = edges,
            relatedNodes = related + node,
            aliases = aliases.byEntity(nodeId).map { it.toDomain() },
            events = eventsFor(node),
            mergedFrom = rows.filter { it.status == "APPLIED" }.map {
                com.keepsake.domain.graph.MergedRecord(it.id, it.sourceEntityId, it.sourceName)
            },
            truncated = edges.size >= GraphRepository.MAX_LIMIT,
        )
    }

    override suspend fun slice(
        nodeId: String,
        limits: GraphLimits,
        filter: GraphFilter,
    ): GraphSlice? {
        val slice = GraphTraversal(this).explore(
            nodeId,
            limits,
            GraphDirection.BOTH,
            filter.relationshipTypes,
        ) ?: return null
        if (filter.nodeTypes.isEmpty()) return slice
        val steps = slice.steps.filter { it.node.type in filter.nodeTypes }
        val visible = steps.map { it.node.id }.toSet()
        return slice.copy(
            steps = steps,
            relationships = slice.relationships.filter {
                it.sourceNodeId in visible && it.targetNodeId in visible
            },
        )
    }

    override suspend fun relatedDocuments(
        nodeId: String,
        limits: GraphLimits,
    ): List<RelatedDocument> = RelatedDocumentDiscovery(this).find(nodeId, limits).orEmpty()

    override suspend fun mergeSuggestions(nodeId: String): List<EntityMergeSuggestion> {
        val node = node(nodeId) ?: return emptyList()
        if (node.source != NodeSource.ENTITY) return emptyList()
        val candidates = entities.byTypes(node.type.storageTypes()).filter { it.id != nodeId }
        val identities = candidates.map { identityOf(it) }
        val target = identityOf(entities.byId(nodeId) ?: return emptyList())
        val byId = candidates.associateBy { it.id }
        return EntityResolver.candidates(target, identities).mapNotNull { (identity, assessment) ->
            byId[identity.id]?.let { EntityMergeSuggestion(it.toGraphNode(), assessment) }
        }
    }

    override suspend fun integrityReport(): GraphIntegrityReport {
        val rows = relationships.all()
        var missing = 0
        rows.forEach { row ->
            val source = node(row.sourceNodeId)
            val target = node(row.targetNodeId)
            if (source == null || target == null) missing += 1
        }
        return GraphIntegrityReport(
            missingEndpointEdges = missing,
            duplicateEdges = relationships.duplicateKeys().size,
            rejectedEdges = rows.count { it.verificationStatus == ReviewStatus.REJECTED.name },
            checkedEdges = rows.size,
        )
    }

    override suspend fun edgesAround(nodeIds: Set<String>): List<GraphRelationship> {
        if (nodeIds.isEmpty()) return emptyList()
        return relationships.aroundMany(nodeIds, GraphRepository.MAX_LIMIT * 2)
            .mapNotNull { it.toDomain() }
    }

    private suspend fun eventsFor(node: GraphNode): List<GraphEventRef> = when (node.type) {
        GraphNodeType.DOCUMENT -> events.byDocument(GraphNodeIds.rawId(node.id))
        GraphNodeType.EVENT -> listOfNotNull(events.byId(GraphNodeIds.rawId(node.id)))
        else -> events.byEntity(node.id)
    }
        .filter { it.deletedAt == null }
        .map { GraphEventRef(it.id, it.title, it.eventDate, it.category) }

    private suspend fun identityOf(record: EntityRecord): EntityIdentity {
        val stored = aliases.byEntity(record.id).map { it.alias }
        val legacy = record.legacyAliases()
        return EntityIdentity(
            id = record.id,
            type = GraphNodeType.fromStorage(record.entityType),
            name = record.canonicalName,
            normalizedName = record.normalizedName,
            aliases = (stored + legacy).filter { it != record.canonicalName }.toSet(),
            documentIds = links.documentIds(record.id).toSet(),
        )
    }
}
