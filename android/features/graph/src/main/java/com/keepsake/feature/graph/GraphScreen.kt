package com.keepsake.feature.graph

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType

const val GRAPH_LIST = "graph-list"
const val GRAPH_EMPTY = "graph-empty"
const val GRAPH_ERROR = "graph-error"

/** The relationship explorer. Every value is read from [GraphUiState]. */
@Composable
fun GraphScreen(
    state: GraphUiState,
    actions: GraphActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    var createOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        actions.consumeMessage()
    }

    androidx.compose.material3.Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(Dimens.ScreenPadding)
                .testTag(GRAPH_LIST),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        ) {
            item("header") { GraphHeader(state, actions) }
            state.profile?.let { profile ->
                item("identity") { IdentitySection(profile, actions) }
            }
            item("depth") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Depth ${state.depth} of 3",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row {
                        TextButton(onClick = actions.expand, enabled = state.depth < 3) {
                            Text("Expand")
                        }
                        TextButton(onClick = actions.collapse, enabled = state.depth > 1) {
                            Text("Collapse")
                        }
                    }
                }
            }
            item("filters") { FilterSection(state, actions) }
            when {
                state.isLoading -> item("loading") {
                    KeepsakeLoadingIndicator(Modifier.padding(Dimens.SpacingXl))
                }
                state.errorMessage != null -> item("error") {
                    Column(Modifier.testTag(GRAPH_ERROR)) {
                        KeepsakeErrorState(
                            message = state.errorMessage,
                            title = "The graph could not be read",
                        )
                        TextButton(onClick = actions.reset) { Text("Try again") }
                    }
                }
                state.isEmpty -> item("empty") {
                    Column(Modifier.testTag(GRAPH_EMPTY)) {
                        KeepsakeEmptyState(
                            title = "No connections yet",
                            hint = "Relationships appear after a document is analysed. " +
                                "You can also add one by hand.",
                        )
                    }
                }
                state.showList -> item("list") { RelationshipList(state, actions) }
                else -> item("canvas") {
                    Column {
                        RelationshipCanvas(state, actions.selectNode)
                        if (state.truncated) {
                            Text(
                                text = "Showing a bounded part of the graph. Use filters or a node profile to narrow it.",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
            state.profile?.let { profile ->
                item("documents") {
                    ProfileSection("Documents", profile.documents.map { it.second }) { index ->
                        profile.documents.getOrNull(index)?.let { actions.openDocument(it.first) }
                    }
                }
                item("entities") {
                    ProfileSection("Related people and organizations", profile.relatedEntities.map {
                        "${it.type.name.lowercase().replace('_', ' ')}: ${it.label}"
                    }) { index ->
                        profile.relatedEntities.getOrNull(index)?.let { actions.selectNode(it.id) }
                    }
                }
                item("events") {
                    ProfileSection("Events", profile.events.map { event ->
                        listOfNotNull(event.title, event.date).joinToString(" - ")
                    }) { index ->
                        profile.events.getOrNull(index)?.let { actions.openEvent(it.id) }
                    }
                }
                item("related") {
                    ProfileSection("Related documents", profile.relatedDocuments.map { document ->
                        "${document.title} (depth ${document.depth}, ${document.pathLabel})"
                    }) { index ->
                        profile.relatedDocuments.getOrNull(index)?.let {
                            actions.openDocument(it.documentId)
                        }
                    }
                }
                if (profile.mergedFrom.isNotEmpty()) {
                    item("merged") {
                        Column {
                            KeepsakeSectionHeader("Merged records")
                            profile.mergedFrom.forEach { merged ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(merged.label, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { actions.undoMerge(merged.mergeId) }) {
                                        Text("Undo")
                                    }
                                }
                            }
                        }
                    }
                }
                if (profile.mergeSuggestions.isNotEmpty()) {
                    item("suggestions") {
                        Column {
                            KeepsakeSectionHeader("Possible duplicates")
                            profile.mergeSuggestions.forEach { suggestion ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${suggestion.label} (${suggestion.level.name.lowercase().replace('_', ' ')})",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { actions.merge(suggestion.targetId) }) {
                                        Text("Merge")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (state.profile != null) {
                item("add") {
                    TextButton(onClick = { createOpen = true }) { Text("Add relationship") }
                }
            }
        }
    }

    state.selected?.let { profile ->
        NodeDialog(profile, state, actions) { createOpen = true }
    }
    state.selectedEdge?.let { edge ->
        EdgeDialog(edge, state, actions)
    }
    if (createOpen) {
        CreateRelationshipDialog(state, actions) { createOpen = false }
    }
}

@Composable
private fun GraphHeader(state: GraphUiState, actions: GraphActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Relationships",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Row {
            IconButton(onClick = actions.toggleList) {
                Icon(
                    if (state.showList) KeepsakeIcons.Document else KeepsakeIcons.List,
                    contentDescription = if (state.showList) {
                        "Show graph"
                    } else {
                        "Show accessible relationship list"
                    },
                )
            }
            IconButton(onClick = actions.reset) {
                Icon(KeepsakeIcons.Close, contentDescription = "Reset graph view")
            }
        }
    }
    Text(
        text = "${state.nodes.size} nodes and ${state.connectionCount} relationships",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun IdentitySection(profile: GraphProfileUi, actions: GraphActions) {
    Column {
        Text(profile.label, style = MaterialTheme.typography.titleMedium)
        Text(
            text = profile.type.name.lowercase().replace('_', ' '),
            style = MaterialTheme.typography.labelMedium,
        )
        if (profile.aliases.isNotEmpty()) {
            Text(
                text = "Also known as: ${profile.aliases.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        com.keepsake.core.ui.components.KeepsakeDivider()
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            TextButton(onClick = { actions.selectNode(profile.nodeId) }) { Text("Open profile") }
        }
    }
}

@Composable
private fun FilterSection(state: GraphUiState, actions: GraphActions) {
    val presentNodeTypes = state.nodes.map { it.type }.distinct().sortedBy { it.ordinal }
    val presentEdgeTypes = state.edges.map { it.type }.distinct().sortedBy { it.name }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
        ) {
            presentNodeTypes.forEach { type ->
                KeepsakeFilterChip(
                    label = type.name.lowercase().replace('_', ' '),
                    selected = type in state.filter.nodeTypes,
                    onClick = { actions.toggleNodeType(type) },
                )
            }
        }
        if (presentEdgeTypes.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
            ) {
                presentEdgeTypes.forEach { type ->
                    KeepsakeFilterChip(
                        label = type.name.lowercase().replace('_', ' '),
                        selected = type in state.filter.relationshipTypes,
                        onClick = { actions.toggleRelationshipType(type) },
                    )
                }
            }
        }
        if (state.filter.isActive) {
            TextButton(onClick = actions.clearFilters) { Text("Clear filters") }
        }
    }
}

@Composable
private fun RelationshipList(state: GraphUiState, actions: GraphActions) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("graph-relationship-list"),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        KeepsakeSectionHeader("Relationship list")
        state.edges.forEach { edge ->
            val from = state.nodes.firstOrNull { it.id == edge.fromId }
            val to = state.nodes.firstOrNull { it.id == edge.toId }
            TextButton(
                onClick = { actions.selectEdge(edge) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "${from?.label ?: edge.fromId} ${edge.label} ${to?.label ?: edge.toId}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = buildString {
                            append(if (edge.isWeak) "Weak evidence" else "Confident")
                            if (edge.isUserOwned) append(", confirmed by you")
                            edge.evidenceQuote?.let { append(": $it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSection(title: String, rows: List<String>, onClick: (Int) -> Unit) {
    if (rows.isEmpty()) return
    Column {
        KeepsakeSectionHeader(title)
        rows.forEachIndexed { index, row ->
            TextButton(onClick = { onClick(index) }, modifier = Modifier.fillMaxWidth()) {
                Text(row, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun NodeDialog(
    profile: GraphProfileUi,
    state: GraphUiState,
    actions: GraphActions,
    onCreate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = actions.dismissSelection,
        title = { Text(profile.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                Text(profile.type.name.lowercase().replace('_', ' '))
                if (profile.aliases.isNotEmpty()) {
                    Text("Aliases: ${profile.aliases.joinToString(", ")}")
                }
                Text("${profile.relationships.size} relationships, ${profile.documents.size} documents")
                profile.relationships.take(6).forEach { edge ->
                    Text(edge.label, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.type != GraphNodeType.DOCUMENT) {
                    TextButton(onClick = { actions.openEntity(profile.nodeId) }) {
                        Text("Explore this record")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = actions.dismissSelection) { Text("Close") }
        },
        dismissButton = {
            TextButton(onClick = onCreate) { Text("Add relationship") }
        },
    )
}

@Composable
private fun EdgeDialog(edge: GraphEdgeUi, state: GraphUiState, actions: GraphActions) {
    AlertDialog(
        onDismissRequest = actions.dismissSelection,
        title = { Text(edge.type.name.replace('_', ' ').lowercase()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                val from = state.nodes.firstOrNull { it.id == edge.fromId }?.label ?: edge.fromId
                val to = state.nodes.firstOrNull { it.id == edge.toId }?.label ?: edge.toId
                Text("$from to $to")
                Text("Confidence: ${(edge.confidence * 100).toInt()} percent")
                Text(if (edge.isUserOwned) "Confirmed by you" else "Extracted from a document")
                edge.evidenceQuote?.let {
                    Text("Evidence: $it", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { actions.confirmEdge(edge.id) }) { Text("Confirm") }
                TextButton(onClick = { actions.rejectEdge(edge.id) }) { Text("Reject") }
            }
        },
        dismissButton = {
            Row {
                edge.documentId?.let { documentId ->
                    TextButton(onClick = { actions.openDocument(documentId) }) {
                        Text("Open document")
                    }
                }
                TextButton(onClick = { actions.deleteEdge(edge.id) }) { Text("Delete") }
            }
        },
    )
}

@Composable
private fun CreateRelationshipDialog(
    state: GraphUiState,
    actions: GraphActions,
    onClose: () -> Unit,
) {
    val source = state.selected?.nodeId ?: state.rootId
    val targets = state.nodes.filter { it.id != source }
    var targetId by rememberSaveable { mutableStateOf(targets.firstOrNull()?.id) }
    var type by rememberSaveable { mutableStateOf(GraphRelationshipType.RELATED_TO.name) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Add relationship") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                Text("From ${state.profile?.label ?: source}", style = MaterialTheme.typography.bodySmall)
                Text("Target", style = MaterialTheme.typography.labelMedium)
                Column(Modifier.height(160.dp)) {
                    LazyColumn {
                        items(targets) { node ->
                            KeepsakeFilterChip(
                                label = node.label,
                                selected = node.id == targetId,
                                onClick = { targetId = node.id },
                            )
                        }
                    }
                }
                Text("Relationship", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
                ) {
                    GraphRelationshipType.entries.forEach { option ->
                        KeepsakeFilterChip(
                            label = option.name.lowercase().replace('_', ' '),
                            selected = option.name == type,
                            onClick = { type = option.name },
                        )
                    }
                }
            }
        },
        confirmButton = {
            val chosen = targetId
            TextButton(
                enabled = chosen != null,
                onClick = {
                    if (chosen != null) {
                        actions.createRelationship(
                            chosen,
                            GraphRelationshipType.valueOf(type),
                        )
                    }
                    onClose()
                },
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}
