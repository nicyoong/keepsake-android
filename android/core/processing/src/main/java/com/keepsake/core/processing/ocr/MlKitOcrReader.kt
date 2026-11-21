package com.keepsake.core.processing.ocr

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import java.io.Closeable
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * OCR through the bundled Latin ML Kit model. The model ships in the APK, so the first
 * run works offline without a download; the trade-off is a larger install. An unavailable
 * model is reported as retryable instead of being disguised as an empty page.
 */
class MlKitOcrReader(
    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
) : OcrReader, Closeable {

    override suspend fun recognize(bitmap: Bitmap): OcrResult {
        val text = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        } catch (e: Exception) {
            throw DocumentProcessingException(errorFor(e))
        }
        return OcrResult(text.text ?: "")
    }

    override fun close() = recognizer.close()

    private fun errorFor(e: Exception): ProcessingError {
        val code = (e as? MlKitException)?.errorCode
        return if (code == MlKitException.UNAVAILABLE) {
            ProcessingError.OcrUnavailable(e.message)
        } else {
            ProcessingError.OcrFailed(e.message)
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(it) }
        addOnFailureListener { continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }
}
