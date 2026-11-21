package com.keepsake.core.processing.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingLimits
import java.io.File
import java.io.IOException

/**
 * Decodes an image with a sample size chosen from its bounds, so a large photo is not
 * expanded into a full bitmap, and applies the EXIF orientation before OCR.
 */
class ImageLoader(private val maxPixels: Long = ProcessingLimits.MAX_IMAGE_PIXELS) {

    fun load(file: File): Bitmap = try {
        decode(file)
    } catch (e: DocumentProcessingException) {
        throw e
    } catch (e: Exception) {
        throw corrupt()
    }

    private fun decode(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw corrupt()
        var sample = 1
        while (bounds.outWidth.toLong() * bounds.outHeight / (sample * sample) > maxPixels) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: throw corrupt()
        return rotate(decoded, orientation(file))
    }

    private fun orientation(file: File): Int = try {
        ExifInterface(file).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } catch (e: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun rotate(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val rotated = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true,
        )
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun corrupt() = DocumentProcessingException(
        ProcessingError.CorruptDocument("image could not be decoded"),
    )
}
