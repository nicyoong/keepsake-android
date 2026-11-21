package com.keepsake.core.processing.pdf

import android.graphics.Bitmap
import java.io.File

/** Renders one PDF page to a bitmap for OCR. The caller recycles the bitmap. */
fun interface PdfPageRenderer {
    fun render(file: File, pageNumber: Int): Bitmap
}
