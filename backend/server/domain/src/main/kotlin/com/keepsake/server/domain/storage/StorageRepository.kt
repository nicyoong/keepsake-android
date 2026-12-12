package com.keepsake.server.domain.storage

import java.time.Instant
import java.util.UUID

/**
 * Persistence seam for binary metadata. Quota methods must be atomic: reserve,
 * consume and release take a row lock so two sessions cannot oversubscribe an account.
 */
interface StorageRepository {
    fun versionById(ownerId: UUID, versionId: UUID): DocumentVersion?

    fun currentVersion(ownerId: UUID, documentId: UUID): DocumentVersion?

    fun versions(ownerId: UUID, documentId: UUID): List<DocumentVersion>

    fun saveVersion(version: DocumentVersion): DocumentVersion

    fun documentState(ownerId: UUID, documentId: UUID): DocumentState?

    fun setDocumentState(ownerId: UUID, documentId: UUID, state: DocumentState, now: Instant)

    fun session(ownerId: UUID, sessionId: UUID): UploadSession?

    fun findActiveSession(ownerId: UUID, documentId: UUID, expectedSize: Long, expectedSha256: String): UploadSession?

    fun saveSession(session: UploadSession): UploadSession

    fun parts(sessionId: UUID): List<UploadPart>

    fun savePart(sessionId: UUID, part: UploadPart): UploadPart

    fun reserve(ownerId: UUID, sessionId: UUID, bytes: Long, maxBytes: Long, now: Instant)

    fun consume(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant)

    fun release(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant)

    fun quota(ownerId: UUID, maxBytes: Long): StorageQuota

    fun saveDownloadSession(session: DownloadSession)

    fun downloadSession(ownerId: UUID, sessionId: UUID): DownloadSession?

    fun deleteDownloadSessionsBefore(now: Instant): Int

    fun sessionsInState(state: UploadState): List<UploadSession>
}

/** One database transaction for finalization of version, session and quota together. */
interface StorageTransactions {
    fun <T> run(block: () -> T): T
}

/** Told after a binary becomes available so the change feed can carry the new state. */
fun interface BinaryVersionPublished {
    fun published(version: DocumentVersion)
}
