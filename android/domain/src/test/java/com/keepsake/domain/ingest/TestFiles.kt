package com.keepsake.domain.ingest

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/** A real byte source for tests, with a switch for an unreadable stream. */
internal class TestFile(
    override val displayName: String,
    private val bytes: ByteArray,
    override val declaredMimeType: String? = "application/pdf",
    override val declaredSizeBytes: Long? = bytes.size.toLong(),
    private val readable: Boolean = true,
) : ImportableFile {
    var opened: Int = 0
        private set

    override fun openStream(): InputStream {
        opened++
        if (!readable) throw IOException("permission denied")
        return ByteArrayInputStream(bytes)
    }
}

internal val PDF_BYTES = "%PDF-1.7\nbody".toByteArray()
internal val JPEG_BYTES = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
