package com.keepsake.core.processing

import android.graphics.Bitmap
import com.keepsake.core.model.Document
import com.keepsake.core.processing.image.ImageLoader
import com.keepsake.core.processing.ocr.OcrReader
import com.keepsake.core.processing.pdf.PdfBoxTextSource
import com.keepsake.core.processing.pdf.PdfPageRenderer
import com.keepsake.domain.processing.DocumentKind
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.DocumentTextExtractor
import com.keepsake.domain.processing.DocumentTypeDetector
import com.keepsake.domain.processing.EmbeddedTextPolicy
import com.keepsake.domain.processing.ExtractedDocument
import com.keepsake.domain.processing.PageText
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingLimits
import com.keepsake.domain.processing.ProcessingStage
import com.keepsake.domain.processing.TextNormalizer
import com.keepsake.domain.processing.TextSource
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/**
 * PDFs use embedded text first and OCR only the pages that need it, one page at a time.
 * Images are decoded once and recognized as page one. Bitmaps are recycled after use.
 */
class AndroidDocumentTextExtractor(
    private val ocr: OcrReader,
    private val renderer: PdfPageRenderer,
    private val images: ImageLoader = ImageLoader(),
    private val preparePdf: () -> Unit = {},
) : DocumentTextExtractor {

    override suspend fun extract(
        document: Document,
        file: File,
        onStage: suspend (ProcessingStage) -> Unit,
        onProgress: suspend (completedPages: Int, totalPages: Int) -> Unit,
    ): ExtractedDocument = when (DocumentTypeDetector.kindOf(document.type)) {
        DocumentKind.PDF -> extractPdf(file, onStage, onProgress)
        DocumentKind.IMAGE -> extractImage(file, onStage)
        DocumentKind.UNSUPPORTED -> throw DocumentProcessingException(
            ProcessingError.UnsupportedFormat(document.type.name),
        )
    }

    private suspend fun extractPdf(
        file: File,
        onStage: suspend (ProcessingStage) -> Unit,
        onProgress: suspend (Int, Int) -> Unit,
    ): ExtractedDocument {
        onStage(ProcessingStage.EXTRACTING_TEXT)
        preparePdf()
        PdfBoxTextSource.open(file).use { source ->
            val total = minOf(source.pageCount, ProcessingLimits.MAX_PAGES)
            val pages = ArrayList<PageText>(total)
            var ocrPages = 0
            for (number in 1..total) {
                coroutineContext.ensureActive()
                val embedded = TextNormalizer.normalize(source.pageText(number))
                if (!EmbeddedTextPolicy.needsOcr(embedded)) {
                    pages += PageText(number, embedded, TextSource.EMBEDDED)
                } else if (ocrPages < ProcessingLimits.MAX_OCR_PAGES) {
                    onStage(ProcessingStage.RUNNING_OCR)
                    pages += recognizePage(renderer.render(file, number), number, embedded)
                    ocrPages++
                } else {
                    pages += PageText(number, embedded, TextSource.EMBEDDED)
                }
                onProgress(number, total)
            }
            return ExtractedDocument(pages)
        }
    }

    private suspend fun extractImage(
        file: File,
        onStage: suspend (ProcessingStage) -> Unit,
    ): ExtractedDocument {
        onStage(ProcessingStage.RUNNING_OCR)
        val bitmap = images.load(file)
        return try {
            val text = TextNormalizer.normalize(ocr.recognize(bitmap).text)
            ExtractedDocument(listOf(PageText(1, text, TextSource.OCR)))
        } finally {
            bitmap.recycle()
        }
    }

    /** Keeps embedded text when OCR fails for one page, and never claims OCR success. */
    private suspend fun recognizePage(bitmap: Bitmap, pageNumber: Int, embedded: String): PageText {
        return try {
            val result = ocr.recognize(bitmap)
            val text = TextNormalizer.normalize(result.text)
            PageText(pageNumber, text.ifBlank { embedded }, TextSource.OCR, result.confidence)
        } catch (e: DocumentProcessingException) {
            if (e.error.category == com.keepsake.domain.processing.ProcessingErrorCategory.OCR_UNAVAILABLE) throw e
            PageText(pageNumber, embedded, TextSource.EMBEDDED)
        } finally {
            bitmap.recycle()
        }
    }
}
