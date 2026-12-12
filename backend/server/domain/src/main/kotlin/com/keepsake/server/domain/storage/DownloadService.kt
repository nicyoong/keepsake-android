package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import java.io.OutputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

/** Inclusive byte range, already checked against the object size. */
data class ByteRange(val start: Long, val end: Long) {
    val length: Long get() = end - start + 1

    companion object {
        fun parse(header: String?, size: Long): ByteRange? {
            if (header.isNullOrBlank()) return null
            if (!header.startsWith("bytes=") || header.contains(',')) {
                throw BadRequestException("INVALID_RANGE", "Only one byte range is supported")
            }
            val spec = header.removePrefix("bytes=")
            val startText = spec.substringBefore('-')
            val endText = spec.substringAfter('-')
            if (startText.isBlank()) {
                val suffix = endText.toLongOrNull()
                    ?: throw BadRequestException("INVALID_RANGE", "Only one byte range is supported")
                if (suffix <= 0) throw BadRequestException("INVALID_RANGE", "The range is not valid")
                return ByteRange((size - suffix).coerceAtLeast(0), size - 1)
            }
            val start = startText.toLongOrNull()
