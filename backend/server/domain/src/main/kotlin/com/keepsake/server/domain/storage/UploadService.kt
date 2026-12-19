package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.ServiceUnavailableException
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.io.InputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

data class CreateUploadCommand(
    val deviceId: String?,
    val expectedSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
)

data class UploadPartView(
    val partNumber: Int,
    val size: Long,
    val sha256: String,
    val etag: String,
    val alreadyStored: Boolean,
)

data class UploadSessionView(
    val session: UploadSession,
    val uploadedParts: List<UploadPart>,
    val nextPartNumber: Int,
    val uploadedBytes: Long,
)

/**
 * Multipart upload with a transactional quota reservation, per part checksums and a
 * final check of size, SHA-256 and content signature. A completed upload creates one
 * immutable document version.
 */
class UploadService(
    private val documents: DocumentRepository,
    private val repository: StorageRepository,
    private val transactions: StorageTransactions,
    private val storage: StorageProvider,
    private val encryption: StorageEncryption,
    private val policy: StoragePolicy,
    private val publisher: BinaryVersionPublished,
    private val now: () -> Instant = Instant::now,
    private val audit: AuditTrail = NoopAuditTrail,
    private val scanner: DocumentScanner = NoopDocumentScanner,
) {

    fun createSession(ownerId: UUID, documentId: UUID, command: CreateUploadCommand): UploadSessionView {
        documents.findById(ownerId, documentId)
            ?: throw NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")
        val mime = DocumentContentPolicy.requireAcceptable(command.mimeType, command.originalFilename)
        val sha = DocumentContentPolicy.requireSha256(command.sha256)
        val filename = ObjectKeyFactory.sanitizeFilename(command.originalFilename)
        if (command.expectedSize !in 1..policy.maxFileSize) {
            throw BadRequestException("FILE_TOO_LARGE", "The file size is not allowed")
        }
        repository.findActiveSession(ownerId, documentId, command.expectedSize, sha)?.let {
            return view(it)
        }
        val parts = policy.partsFor(command.expectedSize)
        if (parts > policy.maxParts) throw BadRequestException("TOO_MANY_PARTS", "The file needs too many parts")

        val sessionId = UUID.randomUUID()
        val key = ObjectKeyFactory.key(ownerId, documentId, nextVersionNumber(ownerId, documentId))
        val created = UploadSession(
            id = sessionId, documentId = documentId, ownerId = ownerId, deviceId = command.deviceId,
            expectedSize = command.expectedSize, expectedSha256 = sha, mimeType = mime,
            originalFilename = filename, partSize = policy.partSize, expectedParts = parts,
            state = UploadState.ACTIVE, objectKey = key, providerUploadId = "pending",
            storageProvider = storage.name, encryptionAlgorithm = StorageEncryption.ALGORITHM,
            createdAt = now(), updatedAt = now(), expiresAt = now().plus(policy.uploadSessionTtl),
        )
        var session = repository.saveSession(created)
        try {
            repository.reserve(ownerId, sessionId, command.expectedSize, policy.maxQuotaBytes, now())
        } catch (failure: Exception) {
            repository.saveSession(session.copy(state = UploadState.CANCELLED, updatedAt = now()))
            throw failure
        }
        val uploadRef = try {
            storage.initiateMultipart(key, mime)
        } catch (failure: Exception) {
            repository.release(ownerId, sessionId, command.expectedSize, now())
            repository.saveSession(session.copy(state = UploadState.FAILED, updatedAt = now()))
            throw ServiceUnavailableException("STORAGE_UNAVAILABLE", "Storage is not available")
        }
        session = repository.saveSession(session.copy(providerUploadId = uploadRef, updatedAt = now()))
        recordAudit(ownerId, "UPLOAD_STARTED", sessionId)
        return view(session)
    }

    fun session(ownerId: UUID, sessionId: UUID): UploadSessionView = view(requireSession(ownerId, sessionId))

    fun putPart(
        ownerId: UUID,
        sessionId: UUID,
        partNumber: Int,
        sha256: String,
        content: InputStream,
    ): UploadPartView {
        val session = requireActive(ownerId, sessionId)
        val sha = DocumentContentPolicy.requireSha256(sha256)
        if (partNumber !in 1..session.expectedParts) {
            throw BadRequestException("INVALID_PART", "The part number is not in range")
        }
        val expected = expectedPartSize(session, partNumber)
        val bytes = content.readNBytes(expected.toInt())
        if (bytes.size.toLong() != expected || content.read() != -1) {
            throw BadRequestException("PART_SIZE_MISMATCH", "The part size does not match the expected size")
        }
        val actual = sha256(bytes)
        if (actual != sha) throw BadRequestException("PART_CHECKSUM_MISMATCH", "The part checksum does not match")
        repository.parts(session.id).firstOrNull { it.partNumber == partNumber }?.let { existing ->
            if (existing.sha256 == sha && existing.plainSize == expected) {
                return UploadPartView(partNumber, expected, sha, existing.etag, alreadyStored = true)
            }
            throw ConflictException("PART_ALREADY_EXISTS", "This part already has different content")
        }
        val encrypted = encryption.encryptPart(
            bytes.inputStream(), StorageEncryption.associatedData(session.id, partNumber),
        )
        val etag = try {
            storage.uploadPart(session.providerUploadId, session.objectKey, partNumber, encrypted.inputStream(), encrypted.size.toLong())
        } catch (failure: Exception) {
            throw ServiceUnavailableException("STORAGE_UNAVAILABLE", "Storage is not available")
        }
        val part = UploadPart(partNumber, expected, encrypted.size.toLong(), sha, etag, now())
        repository.savePart(session.id, part)
        repository.saveSession(session.copy(updatedAt = now()))
        return UploadPartView(partNumber, expected, sha, etag, alreadyStored = false)
    }

    fun complete(ownerId: UUID, sessionId: UUID): DocumentVersion {
        val session = requireSession(ownerId, sessionId)
        if (session.state == UploadState.COMPLETED) {
            return session.completedVersionId?.let { repository.versionById(ownerId, it) }
                ?: throw ConflictException("UPLOAD_NOT_COMPLETE", "The upload has no version")
        }
        if (session.state in setOf(UploadState.CANCELLED, UploadState.EXPIRED, UploadState.FAILED)) {
            throw ConflictException("UPLOAD_NOT_ACTIVE", "The upload cannot be completed")
        }
        if (session.state == UploadState.ACTIVE && now().isAfter(session.expiresAt)) {
            expire(session)
            throw ConflictException("UPLOAD_EXPIRED", "The upload session has expired")
        }
        val parts = repository.parts(session.id)
        requireAllParts(session, parts)
        if (session.state == UploadState.ACTIVE) {
            try {
                storage.completeMultipart(
                    session.providerUploadId, session.objectKey,
                    parts.sortedBy { it.partNumber }.map { StoragePart(it.partNumber, it.etag) },
                )
            } catch (failure: Exception) {
                throw ServiceUnavailableException("STORAGE_UNAVAILABLE", "Storage is not available")
            }
            repository.saveSession(session.copy(state = UploadState.VERIFYING, updatedAt = now()))
        }
        val verified = try {
            verify(session, parts)
        } catch (failure: IntegrityException) {
            fail(session, parts)
            throw failure
        }
        try {
            scan(session, parts)
        } catch (failure: Exception) {
            fail(session, parts)
            throw failure
        }
        val existing = repository.versionById(ownerId, session.id)
        val version = existing ?: transactions.run {
            val number = nextVersionNumber(ownerId, session.documentId)
            val saved = repository.saveVersion(
                DocumentVersion(
                    id = session.id, documentId = session.documentId, ownerId = ownerId,
                    versionNumber = number, objectKey = session.objectKey,
                    storageProvider = session.storageProvider,
                    originalFilename = session.originalFilename, mimeType = session.mimeType,
                    fileSize = verified.size, sha256 = verified.sha256,
                    encryptionAlgorithm = session.encryptionAlgorithm, state = DocumentState.AVAILABLE,
                    deviceId = session.deviceId, createdAt = now(),
                ),
            )
            repository.consume(ownerId, session.id, session.expectedSize, now())
            repository.setDocumentState(ownerId, session.documentId, DocumentState.AVAILABLE, now())
            repository.saveSession(
                session.copy(state = UploadState.COMPLETED, completedVersionId = saved.id, updatedAt = now()),
            )
            saved
        }
        publisher.published(version)
        recordAudit(ownerId, "UPLOAD_COMPLETED", version.documentId)
        return version
    }

    fun cancel(ownerId: UUID, sessionId: UUID) {
        val session = requireSession(ownerId, sessionId)
        if (session.state == UploadState.COMPLETED) {
            throw ConflictException("UPLOAD_COMPLETED", "A completed upload cannot be cancelled")
        }
        if (session.state != UploadState.CANCELLED) {
            runCatching { storage.cancelMultipart(session.providerUploadId, session.objectKey) }
            runCatching { storage.delete(session.objectKey) }
            repository.release(ownerId, session.id, session.expectedSize, now())
            repository.saveSession(session.copy(state = UploadState.CANCELLED, updatedAt = now()))
        }
    }

    private fun recordAudit(ownerId: UUID, action: String, documentId: UUID) {
        audit.record(
            SecurityAuditEvent(
                accountId = ownerId, actorId = ownerId, action = action,
                resourceType = "DOCUMENT", resourceId = documentId.toString(),
            ),
        )
    }

    private fun view(session: UploadSession) = UploadSessionView(
        session = session,
        uploadedParts = repository.parts(session.id).sortedBy { it.partNumber },
        nextPartNumber = repository.parts(session.id).map { it.partNumber }.toSet()
            .let { used -> (1..session.expectedParts).firstOrNull { it !in used } ?: 0 },
        uploadedBytes = repository.parts(session.id).sumOf { it.plainSize },
    )

    private fun requireSession(ownerId: UUID, sessionId: UUID): UploadSession =
        repository.session(ownerId, sessionId)
            ?: throw NotFoundException("UPLOAD_NOT_FOUND", "Upload not found")

    private fun requireActive(ownerId: UUID, sessionId: UUID): UploadSession {
        val session = requireSession(ownerId, sessionId)
        if (session.state != UploadState.ACTIVE) {
            throw ConflictException("UPLOAD_NOT_ACTIVE", "The upload is not active")
        }
        if (now().isAfter(session.expiresAt)) {
            expire(session)
            throw ConflictException("UPLOAD_EXPIRED", "The upload session has expired")
        }
        return session
    }

    private fun expire(session: UploadSession) {
        runCatching { storage.cancelMultipart(session.providerUploadId, session.objectKey) }
        repository.release(session.ownerId, session.id, session.expectedSize, now())
        repository.saveSession(session.copy(state = UploadState.EXPIRED, updatedAt = now()))
    }

    private fun fail(session: UploadSession, parts: List<UploadPart>) {
        runCatching { storage.delete(session.objectKey) }
        repository.release(session.ownerId, session.id, session.expectedSize, now())
        repository.saveSession(session.copy(state = UploadState.FAILED, updatedAt = now()))
    }

    private fun requireAllParts(session: UploadSession, parts: List<UploadPart>) {
        val numbers = parts.map { it.partNumber }.sorted()
        if (numbers != (1..session.expectedParts).toList()) {
            throw BadRequestException("UPLOAD_INCOMPLETE", "Not every part has been uploaded")
        }
        if (parts.sumOf { it.plainSize } != session.expectedSize) {
            throw BadRequestException("UPLOAD_INCOMPLETE", "The uploaded size does not match")
        }
        parts.forEach {
            if (it.plainSize != expectedPartSize(session, it.partNumber)) {
                throw BadRequestException("PART_SIZE_MISMATCH", "A part has the wrong size")
            }
        }
    }

    private fun verify(session: UploadSession, parts: List<UploadPart>): VerifiedObject {
        val digest = MessageDigest.getInstance("SHA-256")
        var head = ByteArray(0)
        var offset = 0L
        var total = 0L
        for (part in parts.sortedBy { it.partNumber }) {
            val encrypted = storage.open(session.objectKey, offset, part.storedSize)
            val collector = HeadAndDigest(digest, head)
            val written = encrypted.use {
                encryption.decryptTo(it, StorageEncryption.associatedData(session.id, part.partNumber), collector)
            }
            head = collector.head
            if (written != part.plainSize) throw IntegrityException("A part did not decrypt to its expected size")
            total += written
            offset += part.storedSize
        }
        if (total != session.expectedSize) throw IntegrityException("The stored object has the wrong size")
        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        if (sha != session.expectedSha256) throw IntegrityException("The stored object has the wrong checksum")
        if (!DocumentSignature.matches(session.mimeType, head)) {
            throw IntegrityException("The stored object does not match its declared type")
        }
        return VerifiedObject(total, sha)
    }

    private fun scan(session: UploadSession, parts: List<UploadPart>) {
        var offset = 0L
        val streams = parts.sortedBy { it.partNumber }.map { part ->
            val encrypted = storage.open(session.objectKey, offset, part.storedSize)
            offset += part.storedSize
            encryption.decryptingStream(encrypted, StorageEncryption.associatedData(session.id, part.partNumber))
        }
        java.io.SequenceInputStream(java.util.Collections.enumeration(streams)).use { scanner.requireClean(it) }
    }

    private fun expectedPartSize(session: UploadSession, partNumber: Int): Long {
        val last = session.expectedParts
        return if (partNumber < last) session.partSize else session.expectedSize - session.partSize * (last - 1)
    }

    private fun nextVersionNumber(ownerId: UUID, documentId: UUID): Int =
        (repository.currentVersion(ownerId, documentId)?.versionNumber ?: 0) + 1

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private data class VerifiedObject(val size: Long, val sha256: String)

    private class HeadAndDigest(private val digest: MessageDigest, initialHead: ByteArray) : java.io.OutputStream() {
        var head: ByteArray = initialHead
        private var captured = initialHead.size

        override fun write(b: Int) {
            digest.update(b.toByte())
            if (captured < HEAD_BYTES) append(byteArrayOf(b.toByte()))
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            digest.update(b, off, len)
            if (captured < HEAD_BYTES) {
                val take = minOf(HEAD_BYTES - captured, len)
                append(b.copyOfRange(off, off + take))
            }
        }

        private fun append(bytes: ByteArray) {
            head += bytes
            captured += bytes.size
        }

        companion object {
            private const val HEAD_BYTES = 16
        }
    }
}
