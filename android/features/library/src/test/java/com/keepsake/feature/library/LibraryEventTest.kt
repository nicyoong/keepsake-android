package com.keepsake.feature.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryEventTest {

    @Test
    fun `a finished deletion is reported to the user`() {
        assertEquals("Deleted 2", LibraryUiEvent.Deleted(2).message())
    }

    @Test
    fun `a failed deletion is reported to the user`() {
        assertEquals("Could not delete 2", LibraryUiEvent.DeleteFailed(2).message())
    }
}
