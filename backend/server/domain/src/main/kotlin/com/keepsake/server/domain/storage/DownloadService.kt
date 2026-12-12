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
                ?: throw BadRequestException("INVALID_RANGE", "The range is not valid")
            val end = endText.toLongOrNull() ?: (size - 1)
            if (start < 0 || start >= size || end < start) {
                throw BadRequestException("INVALID_RANGE", "The range is not valid")
            }
            return ByteRange(start, minOf(end, size - 1))
        }
    }
}

data class DownloadPlan(
    val session: DownloadSession,
    val version: DocumentVersion,
    val range: ByteRange?,
) {
    val partial: Boolean get() = range != null
    val contentLength: Long get() = range?.length ?: version.fileSize
}

data class DownloadResult(
    val version: DocumentVersion,
    val bytesWritten: Long,
    val totalSize: Long,
    val sha256: String,
    val partial: Boolean,
)

/** Authorizes a short lived download and streams the decrypted object in parts. */
class DownloadService(
    private val repository: StorageRepository,
    private val storage: StorageProvider,
    private val encryption: StorageEncryption,
    private val policy: StoragePolicy,
    private val now: () -> Instant = Instant::now,
) {

    fun createSession(
        ownerId: UUID,
        documentId: UUID,
        versionId: UUID?,
        deviceId: String?,
    ): DownloadSession {
        val version = if (versionId == null) {
            repository.currentVersion(ownerId, documentId)
        } else {
            repository.versionById(ownerId, versionId)?.takeIf { it.documentId == documentId }
        } ?: throw NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")
