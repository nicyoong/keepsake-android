package com.keepsake.core.processing

import android.graphics.Bitmap
import com.keepsake.core.processing.ocr.OcrReader
import com.keepsake.core.processing.ocr.OcrResult
import com.keepsake.core.processing.pdf.PdfPageRenderer
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import java.io.File

internal class FakeOcrReader(
    var text: String = "Recognized text from the scan",
    var failure: ProcessingError? = null,
) : OcrReader {
    var calls = 0

    override suspend fun recognize(bitmap: Bitmap): OcrResult {
        calls++
        failure?.let { throw DocumentProcessingException(it) }
        return OcrResult(text)
    }
}

internal class FakePdfPageRenderer : PdfPageRenderer {
    val pages = mutableListOf<Int>()

    override fun render(file: File, pageNumber: Int): Bitmap {
        pages += pageNumber
        return Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
    }
}
