package com.keepsake.core.processing.pdf

import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.Closeable
import java.io.File
import java.io.IOException

/**
 * Random access to the embedded text of a PDF. PDFBox reads the file through a buffered
 * random access handle, so a large document is not copied into memory, and one page is
 * stripped at a time. Encrypted and malformed files are reported, never guessed at.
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
        fun open(file: File): PdfBoxTextSource {
            val document = try {
                PDDocument.load(file)
            } catch (e: InvalidPasswordException) {
                throw DocumentProcessingException(ProcessingError.EncryptedDocument())
            } catch (e: IOException) {
                throw DocumentProcessingException(ProcessingError.CorruptDocument(e.message))
            }
            if (document.isEncrypted) {
                document.close()
                throw DocumentProcessingException(ProcessingError.EncryptedDocument())
            }
            return PdfBoxTextSource(document)
        }
    }
}
