package com.keepsake.core.processing.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.keepsake.domain.processing.DocumentProcessingException
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingLimits
import java.io.File

/**
 * Renders one page at a bounded width for OCR. The descriptor, renderer and page are
 * closed after every call, so native memory does not accumulate across a large document.
 */
class AndroidPdfPageRenderer(
    private val maxWidth: Int = ProcessingLimits.MAX_RENDER_WIDTH,
) : PdfPageRenderer {

    override fun render(file: File, pageNumber: Int): Bitmap {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (pageNumber < 1 || pageNumber > renderer.pageCount) {
                    throw DocumentProcessingException(
                        ProcessingError.CorruptDocument("page $pageNumber is missing"),
                    )
                }
                renderer.openPage(pageNumber - 1).use { page ->
                    val scale = minOf(2f, maxWidth.toFloat() / page.width)
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).toInt().coerceAtLeast(1),
                        (page.height * scale).toInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    )
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                }
            }
        }
    }
}
