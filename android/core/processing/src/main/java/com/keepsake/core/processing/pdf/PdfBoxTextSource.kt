package com.keepsake.core.processing.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.Closeable
import java.io.File

/**
 * Random access to the embedded text of a PDF. PDFBox reads the file through a buffered
 * random access handle, so a large document is not copied into memory, and one page is
 * stripped at a time.
 */
class PdfBoxTextSource private constructor(private val document: PDDocument) : Closeable {

    val pageCount: Int
        get() = document.numberOfPages

    fun pageText(pageNumber: Int): String {
        val stripper = PDFTextStripper()
        stripper.startPage = pageNumber
        stripper.endPage = pageNumber
        return stripper.getText(document)
    }

    override fun close() = document.close()

    companion object {
        fun open(file: File): PdfBoxTextSource = PdfBoxTextSource(PDDocument.load(file))
    }
}
