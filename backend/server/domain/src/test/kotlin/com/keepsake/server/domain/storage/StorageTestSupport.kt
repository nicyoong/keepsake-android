package com.keepsake.server.domain.storage

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

class FakeDocuments : DocumentRepository {
    val rows = mutableMapOf<UUID, DocumentMetadata>()

    fun add(ownerId: UUID, id: UUID = UUID.randomUUID()): DocumentMetadata {
        val document = DocumentMetadata(
            id = id, ownerId = ownerId, clientId = null, title = "Lease",
            originalFilename = "lease.pdf", mimeType = "application/pdf", fileSize = 16,
            documentType = DocumentType.PDF, creationDate = LocalDate.of(2026, 1, 1),
            lastModifiedAt = null, processingStatus = ProcessingStatus.READY, tags = emptyList(),
            createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH,
        )
        rows[id] = document
        return document
    }

    override fun findById(ownerId: UUID, id: UUID) =
        rows[id]?.takeIf { it.ownerId == ownerId }

    override fun findByClientId(ownerId: UUID, clientId: String) = null
    override fun findAll(ownerId: UUID, page: Int, size: Int) =
        PageResult(rows.values.filter { it.ownerId == ownerId }, page, size, rows.size.toLong())

    override fun save(document: DocumentMetadata) = document.also { rows[it.id] = it }
    override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = rows.remove(id) != null
}

class InMemoryStorageRepository(private val maxBytes: Long = 1024) : StorageRepository {
    private val versions = mutableMapOf<UUID, DocumentVersion>()
    private val sessions = mutableMapOf<UUID, UploadSession>()
    private val partRows = mutableMapOf<UUID, MutableList<UploadPart>>()
    private val states = mutableMapOf<UUID, DocumentState>()
    private val downloads = mutableMapOf<UUID, DownloadSession>()
    private val reservations = mutableMapOf<UUID, Long>()
    private var used = 0L
    private var reserved = 0L

    override fun versionById(ownerId: UUID, versionId: UUID) =
        versions[versionId]?.takeIf { it.ownerId == ownerId }

    override fun currentVersion(ownerId: UUID, documentId: UUID) =
        versions.values.filter { it.ownerId == ownerId && it.documentId == documentId }
            .maxByOrNull { it.versionNumber }

    override fun versions(ownerId: UUID, documentId: UUID) =
        versions.values.filter { it.ownerId == ownerId && it.documentId == documentId }
            .sortedBy { it.versionNumber }

    override fun saveVersion(version: DocumentVersion) =
        version.also { versions[it.id] = it }

    override fun documentState(ownerId: UUID, documentId: UUID) = states[documentId]

    override fun setDocumentState(ownerId: UUID, documentId: UUID, state: DocumentState, now: Instant) {
        states[documentId] = state
    }

    override fun session(ownerId: UUID, sessionId: UUID) =
        sessions[sessionId]?.takeIf { it.ownerId == ownerId }

    override fun findActiveSession(ownerId: UUID, documentId: UUID, expectedSize: Long, expectedSha256: String) =
        sessions.values.firstOrNull {
            it.ownerId == ownerId && it.documentId == documentId && it.state == UploadState.ACTIVE &&
                it.expectedSize == expectedSize && it.expectedSha256 == expectedSha256
        }

    override fun saveSession(session: UploadSession) = session.also { sessions[it.id] = it }

    override fun parts(sessionId: UUID) = partRows[sessionId].orEmpty().toList()

    override fun savePart(sessionId: UUID, part: UploadPart) =
        part.also { partRows.getOrPut(sessionId) { mutableListOf() }.add(it) }

    override fun reserve(ownerId: UUID, sessionId: UUID, bytes: Long, maxBytes: Long, now: Instant) {
        if (maxBytes - used - reserved < bytes) {
            throw ConflictException("QUOTA_EXCEEDED", "The account storage quota is exhausted")
        }
        reservations[sessionId] = bytes
        reserved += bytes
    }

    override fun consume(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant) {
        val held = reservations.remove(sessionId) ?: return
        reserved -= held
        used += held
    }

    override fun release(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant) {
        val held = reservations.remove(sessionId) ?: return
        reserved -= held
    }

    override fun quota(ownerId: UUID, maxBytes: Long) =
        StorageQuota(ownerId, maxBytes, used, reserved)

    override fun saveDownloadSession(session: DownloadSession) {
        downloads[session.id] = session
    }

    override fun downloadSession(ownerId: UUID, sessionId: UUID) =
        downloads[sessionId]?.takeIf { it.ownerId == ownerId }

    override fun deleteDownloadSessionsBefore(now: Instant): Int {
        val expired = downloads.values.filter { it.expiresAt.isBefore(now) }
        expired.forEach { downloads.remove(it.id) }
        return expired.size
    }

    override fun sessionsInState(state: UploadState) = sessions.values.filter { it.state == state }

    fun reservationsHeld(): Long = reserved
    fun usedBytes(): Long = used
}

/** A provider that delegates to a real one and can fail on demand. */
class FlakyStorageProvider(private val delegate: StorageProvider) : StorageProvider by delegate {
    var failOnInitiate = false
    var failOnUploadPart = false
    var failOnComplete = false
    var truncatedBytes: Int? = null

    override fun initiateMultipart(key: String, contentType: String): String {
        if (failOnInitiate) throw IllegalStateException("storage is down")
        return delegate.initiateMultipart(key, contentType)
    }

    override fun uploadPart(
        uploadRef: String,
        key: String,
        partNumber: Int,
        content: InputStream,
        size: Long,
    ): String {
        if (failOnUploadPart) throw IllegalStateException("storage is down")
        return delegate.uploadPart(uploadRef, key, partNumber, content, size)
    }

    override fun open(key: String, offset: Long, length: Long?): InputStream {
        val stream = delegate.open(key, offset, length)
        val limit = truncatedBytes ?: return stream
        return stream.readNBytes(limit).inputStream()
    }

    override fun completeMultipart(uploadRef: String, key: String, parts: List<StoragePart>) =
        if (failOnComplete) throw IllegalStateException("storage is down")
        else delegate.completeMultipart(uploadRef, key, parts)
}

object StorageTestData {
    fun key(): String = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 7).toByte() })
}

class MutableClock(private var value: Instant) : () -> Instant {
    override fun invoke(): Instant = value
    fun advance(seconds: Long) {
        value = value.plusSeconds(seconds)
    }
}

fun pdfBytes(times: Int = 3): ByteArray =
    ("%PDF-1.7\n% Keepsake test document\n" + "content line\n".repeat(times)).toByteArray()

fun sha256(bytes: ByteArray): String =
    java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }
