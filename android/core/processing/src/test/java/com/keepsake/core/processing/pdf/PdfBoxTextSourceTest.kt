package com.keepsake.core.processing.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Assert.assertTrue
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
