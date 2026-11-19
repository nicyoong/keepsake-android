package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.components.KeepsakeStatusTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryDocumentRowTest {

    private val lease = Document(
        id = "d1",
        contentHash = "",
        name = "lease.pdf",
        title = "Lease 2024",
        type = DocType.PDF,
        fileSize = 2_048L,
        createdAt = 1_704_067_200_000L,
    )

    @Test
    fun `metadata names the type, size, date and original file name`() {
        val metadata = documentMetadata(lease)

        assertTrue(metadata.startsWith("PDF, 2 KB, "))
        assertTrue(metadata.endsWith(", lease.pdf"))
        assertFalse(documentMetadata(lease.copy(title = "lease.pdf")).endsWith(", lease.pdf"))
    }

    @Test
    fun `status tones mark ready and failed work`() {
        assertEquals(KeepsakeStatusTone.Success, statusTone(IngestState.READY))
        assertEquals(KeepsakeStatusTone.Danger, statusTone(IngestState.FAILED))
        assertEquals(KeepsakeStatusTone.Neutral, statusTone(IngestState.QUEUED))
        assertEquals(KeepsakeStatusTone.Accent, statusTone(IngestState.PARSING))
    }
}
