package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.ServiceUnavailableException
import com.keepsake.server.domain.documents.DocumentRepository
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
        return view(session)
    }

    fun session(ownerId: UUID, sessionId: UUID): UploadSessionView = view(requireSession(ownerId, sessionId))
