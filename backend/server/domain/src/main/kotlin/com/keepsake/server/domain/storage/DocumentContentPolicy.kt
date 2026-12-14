package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException

/**
 * Checks a declared document type before bytes are accepted. The filename extension is
 * never used to decide the type, and the stored bytes are checked again at
 * finalization through [DocumentSignature].
 */
object DocumentContentPolicy {

    val allowedMimeTypes: Set<String> = setOf(
        "application/pdf",
        "image/png",
        "image/jpeg",
        "image/webp",
        "text/plain",
        "text/markdown",
        "text/csv",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    )

    fun requireAcceptable(mimeType: String, filename: String): String {
        val mime = mimeType.trim().lowercase()
        if (mime !in allowedMimeTypes) {
            throw BadRequestException("UNSUPPORTED_MEDIA_TYPE", "This document type is not allowed")
        }
        return mime
    }

    fun requireSha256(value: String): String {
        val sha = value.trim().lowercase()
        if (!sha.matches(Regex("[0-9a-f]{64}"))) {
            throw BadRequestException("INVALID_CHECKSUM", "The checksum must be 64 hexadecimal characters")
        }
        return sha
    }
}

/** Leading byte signatures for the formats the allow list accepts. */
object DocumentSignature {

    fun matches(mimeType: String, head: ByteArray): Boolean {
        if (head.isEmpty()) return false
        return when (mimeType) {
            "application/pdf" -> head.startsWithAscii("%PDF-")
            "image/png" -> head.startsWith(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            )
            "image/jpeg" -> head.size >= 3 &&
                head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() && head[2] == 0xFF.toByte()
            "image/webp" -> head.startsWithAscii("RIFF") && head.size >= 12 &&
                String(head, 8, 4, Charsets.US_ASCII) == "WEBP"
            else -> true
        }
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun ByteArray.startsWithAscii(prefix: String): Boolean =
        startsWith(prefix.toByteArray(Charsets.US_ASCII))
}
