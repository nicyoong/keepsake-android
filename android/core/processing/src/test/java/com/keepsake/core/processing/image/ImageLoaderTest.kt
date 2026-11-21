package com.keepsake.core.processing.image

import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImageLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a large image is sampled under the pixel limit`() {
        val bitmap = ImageLoader(maxPixels = 100_000).load(image(800, 800))

        assertTrue(bitmap.width.toLong() * bitmap.height <= 100_000)
    }

    @Test
    fun `exif rotation is applied before ocr`() {
        val file = image(40, 20, CompressFormat.JPEG)
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val bitmap = ImageLoader().load(file)

        assertEquals(20, bitmap.width)
        assertEquals(40, bitmap.height)
    }

    private enum class CompressFormat { PNG, JPEG }

    private fun image(width: Int, height: Int, format: CompressFormat = CompressFormat.PNG): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        val file = File(folder.root, "image.${format.name.lowercase()}")
        FileOutputStream(file).use {
            bitmap.compress(
                if (format == CompressFormat.JPEG) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG,
                100,
                it,
            )
        }
        bitmap.recycle()
        return file
    }
}
