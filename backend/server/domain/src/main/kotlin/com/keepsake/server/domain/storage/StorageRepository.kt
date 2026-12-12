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
