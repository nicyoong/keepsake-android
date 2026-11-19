package com.keepsake.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {

    @Test
    fun `a document route keeps the document it opens`() {
        assertEquals("doc-1", DocumentDetailRoute("doc-1").documentId)
    }
}
