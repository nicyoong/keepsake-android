package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType

/** What a file actually is, based on its leading bytes rather than its name. */
data class DetectedFormat(
    val type: DocType,
    val mimeType: String,
    val extension: String,
)

/** Recognizes the formats v1 accepts. The extension is chosen here, never from a name. */
object FileSignature {
    private val PDF = "%PDF-".toByteArray()
    private val PNG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())

    fun detect(header: ByteArray): DetectedFormat? = when {
        header.startsWith(PDF) -> DetectedFormat(DocType.PDF, "application/pdf", "pdf")
        header.startsWith(PNG) -> DetectedFormat(DocType.IMG, "image/png", "png")
        header.startsWith(JPEG) -> DetectedFormat(DocType.IMG, "image/jpeg", "jpg")
        else -> null
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
}
