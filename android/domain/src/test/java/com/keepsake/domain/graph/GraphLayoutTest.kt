package com.keepsake.domain.graph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class GraphLayoutTest {

    private val root = GraphNode(
        "document:d1",
        GraphNodeType.DOCUMENT,
        "Invoice",
        createdAt = 1L,
        updatedAt = 1L,
        source = NodeSource.DOCUMENT,
    )

    private fun step(id: String, type: GraphNodeType, depth: Int) = GraphStep(
        GraphNode(id, type, id, createdAt = 1L, updatedAt = 1L, source = NodeSource.ENTITY),
        depth,
    )

    @Test
    fun `the root sits in the centre and each depth gets its own ring`() {
        val slice = GraphSlice(
            root = root,
            steps = listOf(
                GraphStep(root, 0),
                step("ent_org", GraphNodeType.ORGANIZATION, 1),
                step("ent_loc", GraphNodeType.LOCATION, 1),
                step("ent_person", GraphNodeType.PERSON, 2),
            ),
            relationships = emptyList(),
            truncated = false,
        )

        val layout = GraphLayoutEngine.layout(slice, ringSpacing = 100f, padding = 50f)

        val center = layout.point("document:d1")!!
        assertEquals(layout.centerX, center.x, 0.01f)
        assertEquals(layout.centerY, center.y, 0.01f)
        val depthOne = layout.points.filter { it.depth == 1 }
        assertEquals(2, depthOne.size)
        assertEquals(
            100f,
            kotlin.math.hypot(depthOne[0].x - center.x, depthOne[0].y - center.y),
            0.5f,
        )
        assertNotEquals(depthOne[0].y, depthOne[1].y, 0.01f)
        assertTrue(layout.points.all { it.x >= 0f && it.y >= 0f })
    }

    @Test
    fun `the same slice lays out the same way regardless of input order`() {
        val steps = listOf(
            GraphStep(root, 0),
            step("ent_org", GraphNodeType.ORGANIZATION, 1),
            step("ent_loc", GraphNodeType.LOCATION, 1),
        )
        val first = GraphLayoutEngine.layout(GraphSlice(root, steps, emptyList(), false))
        val second = GraphLayoutEngine.layout(
            GraphSlice(root, steps.reversed(), emptyList(), false),
        )

        assertEquals(
            first.points.map { it.nodeId to it.x },
            second.points.map { it.nodeId to it.x },
        )
    }

    @Test
    fun `a single node layout still has a canvas`() {
        val layout = GraphLayoutEngine.layout(
            GraphSlice(root, listOf(GraphStep(root, 0)), emptyList(), false),
        )

        assertEquals(1, layout.points.size)
        assertTrue(layout.width > 0f)
        assertTrue(layout.height > 0f)
    }
}
