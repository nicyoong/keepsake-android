package com.keepsake.core.processing.pdf

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** Initializes the PDFBox font assets once per process before any PDF is parsed. */
@Singleton
class PdfBoxResources @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val initialized = AtomicBoolean(false)

    fun ensureReady() {
        if (initialized.compareAndSet(false, true)) {
            PDFBoxResourceLoader.init(context)
        }
    }
}
