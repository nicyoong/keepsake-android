package com.keepsake.domain.processing

import com.keepsake.core.model.DocType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingPlanningTest {

    @Test
    fun `only pdf and images have an extraction strategy`() {
        assertEquals(DocumentKind.PDF, DocumentTypeDetector.kindOf(DocType.PDF))
        assertEquals(DocumentKind.IMAGE, DocumentTypeDetector.kindOf(DocType.IMG))
        listOf(DocType.DOCX, DocType.XLSX, DocType.PPTX, DocType.TXT, DocType.MD, DocType.CSV)
            .forEach { assertEquals(DocumentKind.UNSUPPORTED, DocumentTypeDetector.kindOf(it)) }
    }

    @Test
    fun `processing limits bound one background run`() {
        assertEquals(500, ProcessingLimits.MAX_PAGES)
        assertEquals(200, ProcessingLimits.MAX_OCR_PAGES)
        assertEquals(800, ProcessingLimits.chunkConfig.targetSize)
        assertTrue(ProcessingLimits.MAX_CHUNKS > ProcessingLimits.MAX_PAGES)
        assertTrue(ProcessingLimits.MAX_RENDER_WIDTH in 1..4_096)
    }
}
