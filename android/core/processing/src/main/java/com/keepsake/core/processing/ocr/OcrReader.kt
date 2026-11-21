package com.keepsake.core.processing.ocr

import android.graphics.Bitmap

/** One recognized page. A null confidence means the engine did not report one. */
data class OcrResult(val text: String, val confidence: Float? = null)

/** Recognizes text in an already decoded, correctly oriented bitmap. */
interface OcrReader {
    suspend fun recognize(bitmap: Bitmap): OcrResult
}
