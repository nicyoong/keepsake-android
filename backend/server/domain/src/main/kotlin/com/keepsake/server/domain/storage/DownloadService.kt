package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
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
    private val audit: AuditTrail = NoopAuditTrail,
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
        if (!version.isAvailable) {
            throw ConflictException("DOCUMENT_NOT_AVAILABLE", "The document binary is not available")
        }
        val session = DownloadSession(
            id = UUID.randomUUID(), documentId = documentId, ownerId = ownerId,
            versionId = version.id, deviceId = deviceId, createdAt = now(),
            expiresAt = now().plus(policy.downloadSessionTtl),
        )
        repository.saveDownloadSession(session)
        recordAudit(ownerId, "DOWNLOAD_CREATED", documentId)
        return session
    }

    /** Resolves everything a response needs before the first byte is written. */
    fun plan(ownerId: UUID, sessionId: UUID, rangeHeader: String?): DownloadPlan {
        val session = repository.downloadSession(ownerId, sessionId)
            ?: throw NotFoundException("DOWNLOAD_NOT_FOUND", "Download not found")
        if (now().isAfter(session.expiresAt)) {
            throw ConflictException("DOWNLOAD_EXPIRED", "The download has expired")
        }
        val version = repository.versionById(ownerId, session.versionId)
            ?: throw NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")
        if (!version.isAvailable) {
            throw ConflictException("DOCUMENT_NOT_AVAILABLE", "The document binary is not available")
        }
        val range = ByteRange.parse(rangeHeader, version.fileSize)
        return DownloadPlan(session, version, range)
    }

    fun stream(plan: DownloadPlan, out: OutputStream): DownloadResult {
        val version = plan.version
        val range = plan.range
        val parts = repository.parts(version.id).sortedBy { it.partNumber }
        if (parts.isEmpty()) throw NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")
        val digest = MessageDigest.getInstance("SHA-256")
        var position = 0L
        storage.open(version.objectKey).use { stream ->
            for (part in parts) {
                if (range != null && position + part.plainSize <= range.start) {
                    stream.skipNBytes(part.storedSize)
                    position += part.plainSize
                    continue
                }
                val encrypted = stream.readNBytes(part.storedSize.toInt())
                if (encrypted.size.toLong() != part.storedSize) {
                    throw IntegrityException("The stored object is truncated")
                }
                val output = RangeWriter(out, digest, position, range)
                encryption.decryptTo(
                    encrypted.inputStream(),
                    StorageEncryption.associatedData(version.id, part.partNumber),
                    output,
                )
                position += part.plainSize
            }
        }
        val partial = range != null
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!partial && position != version.fileSize) {
            throw IntegrityException("The stored object has the wrong size")
        }
        if (!partial && actual != version.sha256) {
            throw IntegrityException("The stored object has the wrong checksum")
        }
        recordAudit(plan.session.ownerId, "DOCUMENT_DOWNLOADED", version.documentId)
        return DownloadResult(
            version = version,
            bytesWritten = if (partial) range!!.length else version.fileSize,
            totalSize = version.fileSize,
            sha256 = version.sha256,
            partial = partial,
        )
    }

    fun write(ownerId: UUID, sessionId: UUID, rangeHeader: String?, out: OutputStream): DownloadResult =
        stream(plan(ownerId, sessionId, rangeHeader), out)

    private fun recordAudit(ownerId: UUID, action: String, documentId: UUID) {
        audit.record(
            SecurityAuditEvent(
                accountId = ownerId, actorId = ownerId, action = action,
                resourceType = "DOCUMENT", resourceId = documentId.toString(),
            ),
        )
    }

    private class RangeWriter(
        private val target: OutputStream,
        private val digest: MessageDigest,
        private val startPosition: Long,
        private val range: ByteRange?,
    ) : OutputStream() {
        private var position = startPosition

        override fun write(b: Int) {
            write(byteArrayOf(b.toByte()), 0, 1)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            if (range != null && (position > range.end || position + len <= range.start)) {
                position += len
                return
            }
            val from = if (range != null) maxOf(0, (range.start - position).toInt()) else 0
            val to = if (range != null) minOf(len, (range.end - position + 1).toInt()) else len
            if (from < to) {
                val chunk = b.copyOfRange(off + from, off + to)
                target.write(chunk)
                digest.update(chunk)
            }
            position += len
        }
    }
}
