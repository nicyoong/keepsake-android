package com.keepsake.core.processing

import android.graphics.Bitmap
import android.graphics.Color
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.processing.TextSource
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImageTextExtractionTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val ocr = FakeOcrReader("Invoice total 1 200 EUR")
    private val extractor = AndroidDocumentTextExtractor(ocr, FakePdfPageRenderer())
    private val document = Document("d1", "hash", "receipt.png", DocType.IMG, 1L)

    @Test
    fun `an image is recognized as page one`() = runTest {
        val result = extractor.extract(document, png(), onStage = {}, onProgress = { _, _ -> })

        assertEquals(1, result.pages.size)
        assertEquals(1, result.pages.single().pageNumber)
        assertEquals(TextSource.OCR, result.pages.single().source)
        assertEquals("Invoice total 1 200 EUR", result.pages.single().text)
        assertEquals(1, ocr.calls)
    }

    @Test
    fun `an image without text is stored as an empty page`() = runTest {
        ocr.text = ""

        val result = extractor.extract(document, png(), onStage = {}, onProgress = { _, _ -> })

        assertEquals(TextSource.OCR, result.pages.single().source)
        assertEquals("", result.pages.single().text)
    }

    private fun png(): File {
        val bitmap = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        val file = File(folder.root, "receipt.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }
}
