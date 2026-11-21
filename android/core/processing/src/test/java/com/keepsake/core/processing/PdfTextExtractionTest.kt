package com.keepsake.core.processing

import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.processing.pdf.writePdf
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.TextSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfTextExtractionTest {
    private val ocr = FakeOcrReader()
    private val renderer = FakePdfPageRenderer()
    private val extractor = AndroidDocumentTextExtractor(ocr, renderer)
    private val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)

    private companion object {
        const val FIRST = "First page of the lease agreement covering the flat"
        const val SECOND = "Second page of the lease agreement with signatures"
    }

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun `pages with embedded text are not sent to ocr`() = runTest {
        val result = extractor.extract(
            document,
            writePdf(FIRST, SECOND),
            onStage = {},
            onProgress = { _, _ -> },
        )

        assertEquals(listOf(TextSource.EMBEDDED, TextSource.EMBEDDED), result.pages.map { it.source })
        assertEquals(FIRST, result.pages[0].text)
        assertEquals(0, ocr.calls)
        assertTrue(renderer.pages.isEmpty())
    }

    @Test
    fun `a scanned page in a mixed pdf is recognized on its own`() = runTest {
        val result = extractor.extract(
            document,
            writePdf(FIRST, ""),
            onStage = {},
            onProgress = { _, _ -> },
        )

        assertEquals(2, result.pages.size)
        assertEquals(TextSource.EMBEDDED, result.pages[0].source)
        assertEquals(TextSource.OCR, result.pages[1].source)
        assertEquals("Recognized text from the scan", result.pages[1].text)
        assertEquals(listOf(2), renderer.pages)
        assertEquals(1, ocr.calls)
    }

    @Test
    fun `a failed recognition keeps the embedded text without claiming ocr`() = runTest {
        ocr.failure = ProcessingError.OcrFailed("no model")

        val result = extractor.extract(
            document,
            writePdf("Stamp"),
            onStage = {},
            onProgress = { _, _ -> },
        )

        assertEquals(TextSource.EMBEDDED, result.pages.single().source)
        assertEquals("Stamp", result.pages.single().text)
    }

    @Test
    fun `an unavailable model stops the run`() = runTest {
        ocr.failure = ProcessingError.OcrUnavailable("model missing")

        val error = runCatching {
            extractor.extract(document, writePdf(""), onStage = {}, onProgress = { _, _ -> })
        }.exceptionOrNull()

        assertTrue(error is DocumentProcessingException)
        assertEquals(
            ProcessingError.OcrUnavailable("model missing"),
            (error as DocumentProcessingException).error,
        )
    }
}
