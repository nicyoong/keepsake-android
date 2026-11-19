package com.keepsake.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentDefaultsTest {

    private val document = Document(
        id = "01HX",
        contentHash = "sha256",
        name = "lease.pdf",
        type = DocType.PDF,
        createdAt = 1_700_000_000_000L,
    )

    @Test
    fun `title defaults to the original file name`() {
        assertEquals("lease.pdf", document.title)
        assertEquals("lease.pdf", document.name)
    }

    @Test
    fun `a new document starts local, version one and not deleted`() {
        assertEquals(SyncStatus.LOCAL, document.syncStatus)
        assertEquals(1L, document.version)
        assertEquals(1_700_000_000_000L, document.updatedAt)
        assertNull(document.deletedAt)
        assertFalse(document.isDeleted)
    }

    @Test
    fun `deletedAt marks a tombstone`() {
        assertTrue(document.copy(deletedAt = 1_700_000_001_000L).isDeleted)
    }
}
