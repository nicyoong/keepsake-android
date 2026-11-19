package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibrarySort
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFormatTest {

    @Test
    fun `file sizes stay readable at every scale`() {
        assertEquals("0 B", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("2 KB", formatFileSize(2_048))
        assertEquals("1.5 MB", formatFileSize(1_572_864))
    }

    @Test
    fun `dates render in the given zone`() {
        assertEquals("1 Jan 2024", formatDate(1_704_067_200_000L, ZoneOffset.UTC))
    }

    @Test
    fun `every type and sort has a label`() {
        DocType.entries.forEach { assertTrue(docTypeLabel(it).isNotBlank()) }
        LibrarySort.entries.forEach { assertTrue(sortLabel(it).isNotBlank()) }
        assertEquals("PDF", docTypeLabel(DocType.PDF))
        assertEquals("Recently added", sortLabel(LibrarySort.RECENT))
        assertEquals("Ready", ingestStateLabel(IngestState.READY))
    }
}
