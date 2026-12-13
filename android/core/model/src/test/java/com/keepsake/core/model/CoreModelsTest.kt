package com.keepsake.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CoreModelsTest {

    @Test
    fun `document types map from common mime types`() {
        assertEquals(DocType.PDF, DocType.fromMime("application/pdf"))
        assertEquals(DocType.DOCX, DocType.fromMime("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        assertEquals(DocType.XLSX, DocType.fromMime("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        assertEquals(DocType.PPTX, DocType.fromMime("application/vnd.openxmlformats-officedocument.presentationml.presentation"))
        assertEquals(DocType.TXT, DocType.fromMime("text/plain"))
        assertEquals(DocType.MD, DocType.fromMime("text/markdown"))
        assertEquals(DocType.CSV, DocType.fromMime("text/csv"))
        assertEquals(DocType.IMG, DocType.fromMime("image/png"))
        assertEquals(DocType.IMG, DocType.fromMime("IMAGE/JPEG"))
        assertNull(DocType.fromMime("application/zip"))
    }

    @Test
    fun `only ready and failed are final ingestion states`() {
        assertFalse(IngestState.QUEUED.isFinal)
        assertFalse(IngestState.PARSING.isFinal)
        assertFalse(IngestState.EXTRACTED.isFinal)
        assertFalse(IngestState.EMBEDDED.isFinal)
        assertTrue(IngestState.READY.isFinal)
        assertTrue(IngestState.FAILED.isFinal)
    }

    @Test
    fun `a document defaults its title and update time`() {
        val document = Document(
            id = "d1",
            contentHash = "hash",
            name = "lease.pdf",
            type = DocType.PDF,
            createdAt = 100L,
        )
        assertEquals("lease.pdf", document.title)
        assertEquals(100L, document.updatedAt)
        assertEquals(1L, document.version)
        assertFalse(document.isDeleted)
        document.copy(deletedAt = 200L).let { assertTrue(it.isDeleted) }
    }

    @Test
    fun `chunks and spans keep their evidence position`() {
        val chunk = Chunk(
            id = "c1",
            documentId = "d1",
            seq = 1,
            page = 2,
            section = "Terms",
            text = "Rent is due",
            charStart = 5,
            charEnd = 15,
        )
        assertEquals("Terms", chunk.section)
        assertEquals(10, chunk.charEnd - chunk.charStart)
        val span = Span("s1", chunk.id, 5, 15, SpanKind.EVIDENCE, "e1")
        assertEquals(SpanKind.EVIDENCE, span.kind)
        assertEquals("e1", span.entityRef)
    }

    @Test
    fun `entities and relations keep names and confidence`() {
        val entity = Entity(id = "e1", kind = EntityKind.ORG, canonicalName = "Acme")
        assertEquals("Acme", entity.canonicalName)
        assertEquals(1.0f, entity.confidence)
        val relation = Relation("r1", "e1", "e2", "EMPLOYED_BY", 0.8f, listOf("c1"))
        assertEquals("EMPLOYED_BY", relation.type)
        assertEquals(listOf("c1"), relation.sourceChunkIds)
    }
}
