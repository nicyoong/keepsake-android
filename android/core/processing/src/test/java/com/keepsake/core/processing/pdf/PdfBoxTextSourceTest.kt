package com.keepsake.core.processing.pdf

import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfBoxTextSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun `multi page documents keep their page order`() {
        val file = writePdf("First page of the lease", "Second page of the lease", "Third page")

        PdfBoxTextSource.open(file).use { source ->
            assertEquals(3, source.pageCount)
            assertEquals("First page of the lease", source.pageText(1).trim())
            assertEquals("Second page of the lease", source.pageText(2).trim())
            assertEquals("Third page", source.pageText(3).trim())
        }
    }

    @Test
    fun `an empty page has no embedded text`() {
        PdfBoxTextSource.open(writePdf("Cover", "")).use { source ->
            assertTrue(source.pageText(2).isBlank())
        }
    }

    @Test
    fun `a malformed file is a corrupt document`() {
        val file = File(folder.root, "bad.pdf").apply { writeText("not a pdf") }

        val error = runCatching { PdfBoxTextSource.open(file) }.exceptionOrNull()

        assertTrue(error is DocumentProcessingException)
        assertEquals(ProcessingError.CorruptDocument::class, (error as DocumentProcessingException).error::class)
    }

    @Test
    fun `a password protected file is reported as encrypted`() {
        val file = writePdf("Secret page")

        val protected = File(folder.root, "protected.pdf")
        PDDocument.load(file).use { document ->
            document.protect(
                StandardProtectionPolicy("owner", "user", AccessPermission()),
            )
            document.save(protected)
        }

        val error = runCatching { PdfBoxTextSource.open(protected) }.exceptionOrNull()

        assertTrue(error is DocumentProcessingException)
        assertEquals(ProcessingError.EncryptedDocument::class, (error as DocumentProcessingException).error::class)
    }
}

internal fun writePdf(vararg pages: String): File {
    val folder = File(System.getProperty("java.io.tmpdir"), "keepsake-pdf-${System.nanoTime()}")
    folder.mkdirs()
    val file = File(folder, "sample.pdf")
    PDDocument().use { document ->
        pages.forEach { text ->
            val page = PDPage()
            document.addPage(page)
            PDPageContentStream(document, page).use { content ->
                if (text.isNotEmpty()) {
                    content.beginText()
                    content.setFont(PDType1Font.HELVETICA, 12f)
                    content.newLineAtOffset(72f, 700f)
                    content.showText(text)
                    content.endText()
                }
            }
        }
        document.save(file)
    }
    return file
}
