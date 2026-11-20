package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class IngestionModelsTest {

    @Test
    fun `an importable file exposes only its stream and declared hints`() {
        val file = object : ImportableFile {
            override val displayName = "grant.pdf"
            override val declaredMimeType = "application/pdf"
            override val declaredSizeBytes = 3L
            override fun openStream() = ByteArrayInputStream(byteArrayOf(1, 2, 3))
        }
        assertEquals(3, file.openStream().use { it.readBytes().size })
        assertEquals("application/pdf", file.declaredMimeType)
    }

    @Test
    fun `imported and duplicate results carry the stored identity`() {
        val document = Document(
            id = "d1",
            contentHash = "hash",
            name = "grant.pdf",
            type = DocType.PDF,
            createdAt = 1L,
        )
        assertEquals(document, (IngestionResult.Imported(document) as IngestionResult.Imported).document)
        val duplicate = IngestionResult.Duplicate("d1", "Grant") as IngestionResult.Duplicate
        assertEquals("d1", duplicate.documentId)
        assertEquals("Grant", duplicate.title)
    }

    @Test
    fun `rejected results keep the precise error`() {
        val rejected = IngestionResult.Rejected(IngestionError.EmptyFile)
        assertTrue((rejected as IngestionResult.Rejected).error is IngestionError.EmptyFile)
        assertEquals(
            10L,
            (IngestionError.FileTooLarge(10L) as IngestionError.FileTooLarge).limitBytes,
        )
    }

    @Test
    fun `progress treats a missing total as unknown`() {
        assertEquals(null, ImportProgress(copiedBytes = 4L, totalBytes = null).totalBytes)
    }

    @Test
    fun `a name with a path is reduced to its leaf and cleaned`() {
        assertEquals("grant.pdf", ImportNaming.displayName("../../etc/grant.pdf"))
        assertEquals("notes.png", ImportNaming.displayName("C:\\Users\\a\\notes.png"))
        assertEquals("ab.pdf", ImportNaming.displayName("a\u0000b.pdf"))
    }

    @Test
    fun `a blank or dot only name falls back and long names are bounded`() {
        assertEquals(ImportNaming.FALLBACK_NAME, ImportNaming.displayName(null))
        assertEquals(ImportNaming.FALLBACK_NAME, ImportNaming.displayName("   "))
        assertEquals(ImportNaming.FALLBACK_NAME, ImportNaming.displayName("..."))
        assertEquals(ImportNaming.MAX_NAME_LENGTH, ImportNaming.displayName("x".repeat(400)).length)
    }
}
