package com.keepsake.feature.graph

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.keepsake.domain.graph.GraphLayoutEngine
import com.keepsake.domain.graph.RelatedDocument
import com.keepsake.domain.graph.RelationshipDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns one explorer root, its expansion depth, filters and selection. Every read is a
 * bounded repository call; the view never assembles the graph itself. Writes go through
 * the editor and are followed by a reload, so a failed write cannot leave a state that
 * claims it succeeded.
 */
@HiltViewModel
class GraphViewModel @Inject constructor(
    private val repository: GraphRepository,
    private val editor: GraphEditor,
) : ViewModel() {

    private val _state = MutableStateFlow(GraphUiState())
    val state: StateFlow<GraphUiState> = _state.asStateFlow()

    private val _events = Channel<GraphUiEvent>(Channel.BUFFERED)
    val events: Flow<GraphUiEvent> = _events.receiveAsFlow()

    fun load(documentId: String? = null, entityId: String? = null) {
        val root = when {
            entityId != null -> entityId
            documentId != null -> GraphNodeIds.document(documentId)
            else -> return
        }
        if (_state.value.rootId == root) return
        _state.update {
            it.copy(
                rootId = root,
                depth = 1,
                filter = GraphFilter(),
                selected = null,
                selectedEdge = null,
            )
        }
        refresh()
    }

    fun expand() {
        if (_state.value.depth >= MAX_DEPTH) return
        _state.update { it.copy(depth = it.depth + 1) }
        refresh()
    }

    fun collapse() {
        if (_state.value.depth == 1) return
        _state.update { it.copy(depth = 1) }
        refresh()
    }

    fun reset() {
        _state.update {
            it.copy(depth = 1, filter = GraphFilter(), selected = null, selectedEdge = null)
        }
        refresh()
    }

    fun toggleList() = _state.update { it.copy(showList = !it.showList) }

    fun toggleNodeType(type: GraphNodeType) = updateFilter { filter ->
        filter.copy(
            nodeTypes = if (type in filter.nodeTypes) filter.nodeTypes - type else filter.nodeTypes + type,
        )
    }

    fun toggleRelationshipType(type: GraphRelationshipType) = updateFilter { filter ->
        filter.copy(
            relationshipTypes = if (type in filter.relationshipTypes) {
                filter.relationshipTypes - type
            } else {
                filter.relationshipTypes + type
            },
        )
    }

    fun clearFilters() = updateFilter { GraphFilter() }

    fun selectNode(nodeId: String) {
        viewModelScope.launch {
            runCatching {
                val profile = repository.profile(nodeId) ?: error("This node no longer exists")
                val related = repository.relatedDocuments(nodeId, limits())
                Triple(profile, related, repository.mergeSuggestions(nodeId))
            }.onSuccess { (profile, related, suggestions) ->
                _state.update {
                    it.copy(selected = profile.toUi(related, suggestions), selectedEdge = null)
                }
            }.onFailure { showMessage("The profile could not be read") }
        }
    }

    fun selectEdge(edge: GraphEdgeUi) = _state.update { it.copy(selectedEdge = edge) }

    fun dismissSelection() = _state.update { it.copy(selected = null, selectedEdge = null) }

    fun openDocument(documentId: String) {
        viewModelScope.launch { _events.send(GraphUiEvent.OpenDocument(documentId)) }
    }

    fun openEvent(eventId: String) {
        viewModelScope.launch { _events.send(GraphUiEvent.OpenEvent(eventId)) }
    }

    fun openEntity(entityId: String) {
        _state.update {
            it.copy(rootId = entityId, depth = 1, selected = null, selectedEdge = null)
        }
        refresh()
    }

    fun confirmEdge(id: String) = write("Relationship confirmed") { editor.confirmRelationship(id, now()) }

    fun rejectEdge(id: String) = write("Relationship rejected") { editor.rejectRelationship(id, now()) }

    fun deleteEdge(id: String) = write("Relationship removed") {
        editor.deleteRelationship(id, now())
    }

    fun createRelationship(targetId: String, type: GraphRelationshipType) {
        val source = _state.value.selected?.nodeId ?: _state.value.rootId ?: return
        viewModelScope.launch {
            val id = editor.createRelationship(
                RelationshipDraft(sourceNodeId = source, targetNodeId = targetId, type = type),
                now(),
            )
            if (id == null) {
                showMessage("The relationship could not be created")
            } else {
                showMessage("Relationship created")
                reloadSelection(source)
                refresh()
            }
        }
    }

    fun merge(targetId: String) {
        val source = _state.value.selected?.nodeId ?: _state.value.rootId ?: return
        viewModelScope.launch {
            val id = editor.mergeEntities(source, targetId, now())
            if (id == null) {
                showMessage("These records cannot be merged")
            } else {
                showMessage("Records merged")
                _state.update { it.copy(selected = null) }
                refresh()
            }
        }
    }

    fun undoMerge(mergeId: String) {
        viewModelScope.launch {
            if (editor.undoMerge(mergeId, now())) {
                showMessage("Merge undone")
            } else {
                showMessage("The merge could not be undone")
            }
            refresh()
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    private fun updateFilter(change: (GraphFilter) -> GraphFilter) {
        _state.update { it.copy(filter = change(it.filter)) }
        refresh()
    }

    private fun write(notice: String, action: suspend () -> Boolean) {
        viewModelScope.launch {
            if (action()) {
                showMessage(notice)
                refresh()
                val selected = _state.value.selected
                if (selected != null) reloadSelection(selected.nodeId)
            } else {
                showMessage("The change could not be saved")
            }
        }
    }

    private fun reloadSelection(nodeId: String) {
        viewModelScope.launch {
            val profile = repository.profile(nodeId) ?: return@launch
            val related = repository.relatedDocuments(nodeId, limits())
            val suggestions = repository.mergeSuggestions(nodeId)
            _state.update { it.copy(selected = profile.toUi(related, suggestions)) }
        }
    }

    private fun refresh() {
        val root = _state.value.rootId ?: return
        val request = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val slice = repository.slice(root, limits(), request.filter)
                    ?: error("This record no longer exists")
                Snapshot(
                    slice = slice,
                    profile = repository.profile(root),
                    related = repository.relatedDocuments(root, limits()),
                    suggestions = repository.mergeSuggestions(root),
                )
            }.onSuccess { snapshot ->
                _state.update {
                    it.copy(
                        nodes = snapshot.slice.steps.map { step ->
                            GraphNodeUi(
                                id = step.node.id,
                                label = step.node.displayName,
                                type = step.node.type,
                                aliases = step.node.aliases,
                            )
                        },
                        edges = snapshot.slice.relationships.map { edge -> edge.toUi() },
                        layout = GraphLayoutEngine.layout(snapshot.slice),
                        profile = snapshot.profile?.toUi(snapshot.related, snapshot.suggestions),
                        truncated = snapshot.slice.truncated,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { failure ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = failure.message ?: "The graph could not be read",
                    )
                }
            }
        }
    }

    private fun limits() = GraphLimits(
        maxDepth = _state.value.depth.coerceIn(1, MAX_DEPTH),
        maxNodes = 40 * _state.value.depth + 20,
        maxEdges = 80 * _state.value.depth + 40,
        maxFanOut = 30,
    )

    private fun now() = System.currentTimeMillis()

    private fun showMessage(text: String) = _state.update { it.copy(message = text) }

    private fun GraphRelationship.toUi() = GraphEdgeUi(
        id = id,
        fromId = sourceNodeId,
        toId = targetNodeId,
        type = type,
        confidence = confidence,
        documentId = documentId,
        evidenceQuote = evidence?.quote,
        isUserOwned = isUserOwned,
    )

    private fun GraphNode.toUi() = GraphNodeUi(id, displayName, type, aliases)

    private fun GraphProfile.toUi(
        related: List<RelatedDocument>,
        suggestions: List<com.keepsake.domain.graph.EntityMergeSuggestion>,
    ) = GraphProfileUi(
        nodeId = node.id,
        label = node.displayName,
        type = node.type,
        aliases = aliases.map { it.alias },
        documents = documents.map { it.id to it.title },
        events = events.map { GraphEventUi(it.id, it.title, it.date?.toString()) },
        relatedEntities = relatedNodes.map { it.toUi() },
        relationships = relationships.map { it.toUi() },
        relatedDocuments = related.map {
            RelatedDocumentUi(it.documentId, it.title, it.depth, it.pathLabel, it.isWeak)
        },
        mergeSuggestions = suggestions.map {
            MergeSuggestionUi(
                it.target.id,
                it.target.displayName,
                it.assessment.level,
                it.assessment.score,
            )
        },
        mergedFrom = mergedFrom.map { MergedRecordUi(it.mergeId, it.label) },
    )

    private data class Snapshot(
        val slice: GraphSlice,
        val profile: GraphProfile?,
        val related: List<RelatedDocument>,
        val suggestions: List<com.keepsake.domain.graph.EntityMergeSuggestion>,
    )

    private companion object {
        const val MAX_DEPTH = 3
    }
}
