package com.keepsake.domain.graph

import kotlin.math.cos
import kotlin.math.sin

/** One node position in a deterministic radial layout. */
data class GraphPoint(
    val nodeId: String,
    val x: Float,
    val y: Float,
    val depth: Int,
    val radius: Float,
)

/** Positions plus the bounds needed to size a canvas. */
data class GraphLayout(
    val points: List<GraphPoint>,
    val width: Float,
    val height: Float,
) {
    val centerX: Float get() = width / 2f
    val centerY: Float get() = height / 2f

    fun point(nodeId: String): GraphPoint? = points.firstOrNull { it.nodeId == nodeId }
}

/**
 * Places the root at the centre and each depth on its own ring. Nodes are ordered by type
 * and id before the angle is computed, so the same slice always renders the same way. It
 * is a layout, not a force simulation: no animation loop can freeze the screen.
 */
object GraphLayoutEngine {

    fun layout(
        slice: GraphSlice,
        ringSpacing: Float = 150f,
        padding: Float = 72f,
    ): GraphLayout {
        require(ringSpacing > 0f) { "ring spacing must be positive" }
        val root = slice.root
        val points = mutableListOf(
            GraphPoint(root.id, 0f, 0f, 0, radiusFor(root.type)),
        )
        val byDepth = slice.steps
            .filter { it.node.id != root.id }
            .groupBy { it.depth }
            .toSortedMap()
        byDepth.forEach { (depth, steps) ->
            val ordered = steps.sortedWith(
                compareBy({ it.node.type }, { it.node.displayName }, { it.node.id }),
            )
            val ring = depth * ringSpacing
            ordered.forEachIndexed { index, step ->
                val angle = (2.0 * Math.PI * index / ordered.size) - (Math.PI / 2.0)
                points += GraphPoint(
                    nodeId = step.node.id,
                    x = (ring * cos(angle)).toFloat(),
                    y = (ring * sin(angle)).toFloat(),
                    depth = depth,
                    radius = radiusFor(step.node.type),
                )
            }
        }
        val furthest = points.maxOfOrNull { kotlin.math.hypot(it.x, it.y) + it.radius }
            ?: 0f
        val half = furthest + padding
        return GraphLayout(
            points = points.map { it.copy(x = it.x + half, y = it.y + half) },
            width = half * 2f,
            height = half * 2f,
        )
    }

    fun radiusFor(type: GraphNodeType): Float = when (type) {
        GraphNodeType.DOCUMENT -> 26f
        GraphNodeType.EVENT -> 22f
        GraphNodeType.PERSON, GraphNodeType.ORGANIZATION -> 24f
        GraphNodeType.ASSET, GraphNodeType.PRODUCT -> 22f
        else -> 20f
    }
}
