package com.keepsake.feature.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import kotlin.math.hypot

const val GRAPH_CANVAS = "graph-canvas"

/** Colours distinguish node and relationship families without relying on shape alone. */
object GraphPalette {
    fun node(type: GraphNodeType, dark: Boolean): Color = when (type) {
        GraphNodeType.DOCUMENT -> Color(0xFF3B6FB6)
        GraphNodeType.PERSON -> Color(0xFF2E7D5B)
        GraphNodeType.ORGANIZATION -> Color(0xFF7A4FA3)
        GraphNodeType.EVENT -> Color(0xFFB06A1E)
        GraphNodeType.ASSET -> Color(0xFF8A6D1D)
        GraphNodeType.PRODUCT -> Color(0xFF9A4A6B)
        GraphNodeType.LOCATION -> Color(0xFF2A7F8C)
        GraphNodeType.FINANCIAL_ACCOUNT -> Color(0xFF4A6B2E)
        GraphNodeType.CUSTOM -> Color(0xFF5C5C5C)
    }

    fun edge(type: GraphRelationshipType): Color = when (type) {
        GraphRelationshipType.ISSUED_BY, GraphRelationshipType.ISSUED_TO -> Color(0xFF3B6FB6)
        GraphRelationshipType.OWNED_BY, GraphRelationshipType.BELONGS_TO -> Color(0xFF8A6D1D)
        GraphRelationshipType.EMPLOYED_BY, GraphRelationshipType.PARTICIPATED_IN -> Color(0xFF2E7D5B)
        GraphRelationshipType.COVERED_BY, GraphRelationshipType.EXPIRES_ON -> Color(0xFF9A4A6B)
        else -> Color(0xFF7A7A7A)
    }
}

/**
 * Draws the bounded slice with Compose Canvas. The layout is precomputed, so a tap only
 * measures distances to the visible nodes; no physics loop or recomputation runs per frame.
 */
@Composable
fun RelationshipCanvas(
    state: GraphUiState,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = state.layout ?: return
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textColor = MaterialTheme.colorScheme.onSurface
    val selectedColor = MaterialTheme.colorScheme.primary
    val nodeColor = MaterialTheme.colorScheme.surfaceVariant
    val labelStyle = TextStyle(
        color = textColor,
        fontSize = MaterialTheme.typography.labelSmall.fontSize,
    )
    val labels = remember(state.nodes) { state.nodes.associateBy { it.id } }
    val edges = state.edges
    val horizontal = rememberScrollState()

    Box(modifier.horizontalScroll(horizontal)) {
        Canvas(
            modifier = Modifier
                .size(layout.width.dp, layout.height.dp)
                .testTag(GRAPH_CANVAS)
                .pointerInput(layout, state.nodes) {
                    detectTapGestures { offset ->
                        val tap = Offset(
                            offset.x / density.density,
                            offset.y / density.density,
                        )
                        val hit = layout.points.minByOrNull { point ->
                            hypot(point.x - tap.x, point.y - tap.y)
                        } ?: return@detectTapGestures
                        val distance = hypot(hit.x - tap.x, hit.y - tap.y)
                        if (distance <= hit.radius + 10f) onSelectNode(hit.nodeId)
                    }
                },
        ) {
            val scale = density.density
            edges.forEach { edge ->
                val from = layout.point(edge.fromId) ?: return@forEach
                val to = layout.point(edge.toId) ?: return@forEach
                drawLine(
                    color = GraphPalette.edge(edge.type).copy(alpha = if (edge.isWeak) 0.35f else 0.8f),
                    start = Offset(from.x * scale, from.y * scale),
                    end = Offset(to.x * scale, to.y * scale),
                    strokeWidth = if (edge.isUserOwned) 3.5f * scale else 1.5f * scale,
                )
            }
            layout.points.forEach { point ->
                val center = Offset(point.x * scale, point.y * scale)
                val node = labels[point.nodeId]
                val selected = node?.id == state.selected?.nodeId
                drawCircle(
                    color = node?.let { GraphPalette.node(it.type, false) } ?: nodeColor,
                    radius = point.radius * scale,
                    center = center,
                )
                if (selected) {
                    drawCircle(
                        color = selectedColor,
                        radius = (point.radius + 4f) * scale,
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(3f * scale),
                    )
                }
                val text = measurer.measure(
                    text = node?.label ?: point.nodeId,
                    style = labelStyle,
                    maxLines = 2,
                )
                drawText(
                    textLayoutResult = text,
                    topLeft = Offset(
                        center.x - text.size.width / 2f,
                        center.y + (point.radius + 4f) * scale,
                    ),
                )
            }
        }
    }
}
