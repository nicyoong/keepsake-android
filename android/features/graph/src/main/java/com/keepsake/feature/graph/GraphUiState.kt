package com.keepsake.feature.graph

import com.keepsake.domain.graph.GraphFilter
import com.keepsake.domain.graph.GraphLayout
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.ResolutionLevel

/** A node as the explorer renders it. */
data class GraphNodeUi(
    val id: String,
    val label: String,
    val type: GraphNodeType,
    val aliases: List<String> = emptyList(),
)

/** A directed edge with its evidence and provenance. */
data class GraphEdgeUi(
    val id: String,
    val fromId: String,
    val toId: String,
    val type: GraphRelationshipType,
    val confidence: Float,
    val documentId: String?,
    val evidenceQuote: String?,
    val isUserOwned: Boolean,
) {
    val label: String get() = type.name.replace('_', ' ').lowercase()
    val isWeak: Boolean get() = confidence < 0.5f
}

data class RelatedDocumentUi(
    val documentId: String,
    val title: String,
    val depth: Int,
    val pathLabel: String,
    val isWeak: Boolean,
)

data class GraphEventUi(val id: String, val title: String, val date: String?)

data class MergedRecordUi(val mergeId: String, val label: String)

data class MergeSuggestionUi(
    val targetId: String,
    val label: String,
    val level: ResolutionLevel,
    val score: Float,
)

/** One node profile with the sections the detail sheet shows. */
data class GraphProfileUi(
    val nodeId: String,
    val label: String,
    val type: GraphNodeType,
    val aliases: List<String> = emptyList(),
    val documents: List<Pair<String, String>> = emptyList(),
    val events: List<GraphEventUi> = emptyList(),
    val relatedEntities: List<GraphNodeUi> = emptyList(),
    val relationships: List<GraphEdgeUi> = emptyList(),
    val relatedDocuments: List<RelatedDocumentUi> = emptyList(),
    val mergeSuggestions: List<MergeSuggestionUi> = emptyList(),
    val mergedFrom: List<MergedRecordUi> = emptyList(),
)

/** One immutable value for the whole explorer. */
data class GraphUiState(
    val rootId: String? = null,
    val depth: Int = 1,
    val filter: GraphFilter = GraphFilter(),
    val nodes: List<GraphNodeUi> = emptyList(),
    val edges: List<GraphEdgeUi> = emptyList(),
    val layout: GraphLayout? = null,
    val profile: GraphProfileUi? = null,
    val selected: GraphProfileUi? = null,
    val selectedEdge: GraphEdgeUi? = null,
    val showList: Boolean = false,
    val truncated: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val message: String? = null,
) {
    val isEmpty: Boolean get() = !isLoading && errorMessage == null && nodes.size <= 1

    val connectionCount: Int get() = edges.size

    fun edge(fromId: String, toId: String, type: GraphRelationshipType): GraphEdgeUi? =
        edges.firstOrNull { it.fromId == fromId && it.toId == toId && it.type == type }
}

/** One shot navigation requests. */
sealed interface GraphUiEvent {
    data class OpenDocument(val documentId: String) : GraphUiEvent
    data class OpenEvent(val eventId: String) : GraphUiEvent
}

/** All user intent the screen can send. */
data class GraphActions(
    val expand: () -> Unit,
    val collapse: () -> Unit,
    val reset: () -> Unit,
    val selectNode: (String) -> Unit,
    val selectEdge: (GraphEdgeUi) -> Unit,
    val dismissSelection: () -> Unit,
    val toggleList: () -> Unit,
    val toggleNodeType: (GraphNodeType) -> Unit,
    val toggleRelationshipType: (GraphRelationshipType) -> Unit,
    val clearFilters: () -> Unit,
    val openDocument: (String) -> Unit,
    val openEvent: (String) -> Unit,
    val openEntity: (String) -> Unit,
    val confirmEdge: (String) -> Unit,
    val rejectEdge: (String) -> Unit,
    val deleteEdge: (String) -> Unit,
    val createRelationship: (String, GraphRelationshipType) -> Unit,
    val merge: (String) -> Unit,
    val undoMerge: (String) -> Unit,
    val consumeMessage: () -> Unit,
)
