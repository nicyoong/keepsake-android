package com.keepsake.domain.graph

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** A stored alias with the source that introduced it. */
data class EntityAlias(
    val alias: String,
    val normalizedAlias: String,
    val source: String,
)

/** A document attached to a profile, without its contents. */
data class GraphDocumentRef(
    val id: String,
    val title: String,
    val type: String,
    val createdAt: Long,
    val viaRelationship: GraphRelationshipType? = null,
    val verified: Boolean = true,
)

/** An event attached to a profile. Date only events keep a civil date. */
data class GraphEventRef(
    val id: String,
    val title: String,
    val date: LocalDate?,
    val category: String?,
)

/** One related document plus the path that connects it, so the result is explainable. */
data class RelatedDocument(
    val documentId: String,
    val title: String,
    val depth: Int,
    val path: List<GraphRelationship>,
    val strength: Float,
) {
    init {
        require(depth >= 1) { "a related document is at least one hop away" }
    }

    val pathLabel: String
        get() = path.joinToString(" > ") { it.type.name }

    val isDirect: Boolean get() = depth == 1

    /** A low confidence path is shown as weak and is never presented as a fact. */
    val isWeak: Boolean get() = strength < WEAK_STRENGTH

    companion object {
        const val WEAK_STRENGTH = 0.5f
    }
}

/** One completed merge that produced this record, with the id needed to undo it. */
data class MergedRecord(
    val mergeId: String,
    val sourceEntityId: String,
    val label: String,
)

/** Everything a profile screen renders, assembled in one repository call. */
data class GraphProfile(
    val node: GraphNode,
    val aliases: List<EntityAlias> = emptyList(),
    val relationships: List<GraphRelationship> = emptyList(),
    val relatedNodes: List<GraphNode> = emptyList(),
    val documents: List<GraphDocumentRef> = emptyList(),
    val events: List<GraphEventRef> = emptyList(),
    val mergedFrom: List<MergedRecord> = emptyList(),
    val truncated: Boolean = false,
) {
    val incoming: List<GraphRelationship>
        get() = relationships.filter { it.targetNodeId == node.id }

    val outgoing: List<GraphRelationship>
        get() = relationships.filter { it.sourceNodeId == node.id }
}

/** A suggested duplicate, never applied automatically. */
data class EntityMergeSuggestion(
    val target: GraphNode,
    val assessment: ResolutionAssessment,
)

/** A relationship the user writes by hand. */
data class RelationshipDraft(
    val sourceNodeId: String,
    val targetNodeId: String,
    val type: GraphRelationshipType,
    val description: String? = null,
    val documentId: String? = null,
) {
    init {
        require(sourceNodeId.isNotBlank() && targetNodeId.isNotBlank()) {
            "both endpoints are required"
        }
    }
}

/** Result of an integrity check. A count is reported, no record is silently repaired. */
data class GraphIntegrityReport(
    val missingEndpointEdges: Int = 0,
    val duplicateEdges: Int = 0,
    val rejectedEdges: Int = 0,
    val checkedEdges: Int = 0,
) {
    val isHealthy: Boolean get() = missingEndpointEdges == 0 && duplicateEdges == 0
}

/** What the graph explorer can be filtered by. */
data class GraphFilter(
    val nodeTypes: Set<GraphNodeType> = emptySet(),
    val relationshipTypes: Set<GraphRelationshipType> = emptySet(),
) {
    val isActive: Boolean get() = nodeTypes.isNotEmpty() || relationshipTypes.isNotEmpty()
}

/**
 * The graph data seam. Reads are paged or bounded, writes are transactional, and every
 * mutation reports success rather than throwing past the screen.
 */
interface GraphRepository {
    suspend fun node(nodeId: String): GraphNode?

    fun observeNode(nodeId: String): Flow<GraphNode?>

    suspend fun relationships(
        nodeId: String,
        direction: GraphDirection = GraphDirection.BOTH,
        types: Set<GraphRelationshipType> = emptySet(),
        limit: Int = DEFAULT_LIMIT,
    ): List<GraphRelationship>

    fun observeRelationships(nodeId: String, limit: Int = DEFAULT_LIMIT): Flow<List<GraphRelationship>>

    suspend fun profile(nodeId: String, limits: GraphLimits = GraphLimits.Profile): GraphProfile?

    /** A bounded, filtered slice for the explorer. The repository stays authoritative. */
    suspend fun slice(
        nodeId: String,
        limits: GraphLimits = GraphLimits.Profile,
        filter: GraphFilter = GraphFilter(),
    ): GraphSlice?

    suspend fun relatedDocuments(
        nodeId: String,
        limits: GraphLimits = GraphLimits.Explorer,
    ): List<RelatedDocument>

    suspend fun mergeSuggestions(nodeId: String): List<EntityMergeSuggestion>

    suspend fun integrityReport(): GraphIntegrityReport

    companion object {
        const val DEFAULT_LIMIT = 100
        const val MAX_LIMIT = 400
    }
}

/** Every mutation the user can make. Writes are transactional and audited by the implementation. */
interface GraphEditor {
    suspend fun createRelationship(draft: RelationshipDraft, at: Long): String?

    suspend fun updateRelationshipType(
        relationshipId: String,
        type: GraphRelationshipType,
        at: Long,
    ): Boolean

    suspend fun deleteRelationship(relationshipId: String, at: Long): Boolean

    suspend fun confirmRelationship(relationshipId: String, at: Long): Boolean

    suspend fun rejectRelationship(relationshipId: String, at: Long): Boolean

    suspend fun mergeEntities(sourceId: String, targetId: String, at: Long): String?

    suspend fun undoMerge(mergeId: String, at: Long): Boolean

    suspend fun deleteDocumentRelationships(documentId: String): Int
}

/** A no-op editor for callers and tests that do not own a graph store. */
object NoGraphEditor : GraphEditor {
    override suspend fun createRelationship(draft: RelationshipDraft, at: Long): String? = null
    override suspend fun updateRelationshipType(
        relationshipId: String,
        type: GraphRelationshipType,
        at: Long,
    ): Boolean = false
    override suspend fun deleteRelationship(relationshipId: String, at: Long): Boolean = false
    override suspend fun confirmRelationship(relationshipId: String, at: Long): Boolean = false
    override suspend fun rejectRelationship(relationshipId: String, at: Long): Boolean = false
    override suspend fun mergeEntities(sourceId: String, targetId: String, at: Long): String? = null
    override suspend fun undoMerge(mergeId: String, at: Long): Boolean = false
    override suspend fun deleteDocumentRelationships(documentId: String): Int = 0
}

/** Builds profile views from already loaded rows, so the mapping stays testable. */
object GraphProfileBuilder {

    fun build(
        node: GraphNode,
        relationships: List<GraphRelationship>,
        relatedNodes: List<GraphNode>,
        aliases: List<EntityAlias> = emptyList(),
        events: List<GraphEventRef> = emptyList(),
        mergedFrom: List<MergedRecord> = emptyList(),
        truncated: Boolean = false,
    ): GraphProfile {
        val others = relatedNodes.filter { it.id != node.id }.associateBy { it.id }
        val documents = relationships.mapNotNull { edge -> edge.documentId }
            .distinct()
            .sorted()
            .map { documentId ->
                val documentNode = others[GraphNodeIds.document(documentId)]
                GraphDocumentRef(
                    id = documentId,
                    title = documentNode?.displayName ?: documentId,
                    type = "DOCUMENT",
                    createdAt = documentNode?.createdAt ?: 0L,
                )
            }
        return GraphProfile(
            node = node,
            aliases = aliases.sortedBy { it.normalizedAlias },
            relationships = relationships.sortedWith(compareBy({ it.type.name }, { it.id })),
            relatedNodes = relatedNodes.filter { it.id != node.id }
                .sortedWith(compareBy({ it.type }, { it.displayName }, { it.id })),
            documents = documents,
            events = events.sortedWith(compareBy({ it.date }, { it.title })),
            mergedFrom = mergedFrom,
            truncated = truncated,
        )
    }
}
