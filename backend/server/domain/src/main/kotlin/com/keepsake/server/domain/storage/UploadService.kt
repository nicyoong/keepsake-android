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
