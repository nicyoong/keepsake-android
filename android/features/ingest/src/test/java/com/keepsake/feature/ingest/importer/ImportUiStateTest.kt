package com.keepsake.feature.ingest.importer

import com.keepsake.domain.ingest.ImportProgress
import com.keepsake.domain.ingest.IngestionError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportUiStateTest {

    @Test
    fun `progress updates only the matching item`() {
        val state = ImportUiState(
            items = listOf(ImportItem("a", "a.pdf"), ImportItem("b", "b.pdf")),
        )

        val updated = state.withProgress("b", ImportProgress(copiedBytes = 5, totalBytes = 10))

        assertNull(updated.items.first().totalBytes)
        assertEquals(5L, updated.items.last().copiedBytes)
        assertEquals(0.5f, updated.items.last().fraction)
    }

    @Test
    fun `counts separate imported, duplicate and failed files`() {
        val state = ImportUiState(
            items = listOf(
                ImportItem("a", "a.pdf", ImportStatus.IMPORTED),
                ImportItem("b", "b.pdf", ImportStatus.DUPLICATE),
                ImportItem("c", "c.png", ImportStatus.FAILED),
                ImportItem("d", "d.png", ImportStatus.QUEUED),
            ),
        )

        assertEquals(1, state.importedCount)
        assertEquals(1, state.duplicateCount)
        assertEquals(1, state.failedCount)
        assertEquals(true, state.hasItems)
    }

    @Test
    fun `every rejection has honest wording`() {
        assertEquals(
            "Only PDF and PNG or JPEG images can be imported",
            IngestionError.UnsupportedFormat.message(),
        )
        assertEquals("The file is empty", IngestionError.EmptyFile.message())
        assertEquals(
            "The file is larger than the import limit",
            IngestionError.FileTooLarge(10).message(),
        )
        assertEquals("The file could not be read", IngestionError.Inaccessible.message())
        assertEquals("The import was cancelled", IngestionError.Cancelled.message())
    }
}
