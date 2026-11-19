package com.keepsake.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TagTest {

    @Test
    fun `a tag keeps its id and display name`() {
        val tag = Tag(id = "t1", name = "Lease")

        assertEquals("t1", tag.id)
        assertEquals("Lease", tag.name)
        assertEquals(0L, tag.createdAt)
    }
}
