package com.keepsake.server.domain.storage

import java.time.Instant

data class CleanupReport(
    val expiredSessions: Int,
    val reconciledSessions: Int,
    val failedReconciliations: Int,
    val expiredDownloads: Int,
)

/**
 * Removes abandoned upload state and retries interrupted finalization. A row is never
 * deleted only because it looks inconsistent: an expired multipart upload is aborted
 * first, and a VERIFYING session is completed again, so a crash between the object
 * completion and the database commit is recoverable.
 */
class StorageMaintenance(
    private val repository: StorageRepository,
    private val storage: StorageProvider,
    private val uploads: UploadService,
    private val policy: StoragePolicy,
    private val now: () -> Instant = Instant::now,
) {

    fun run(): CleanupReport {
        val moment = now()
        var expired = 0
        for (session in repository.sessionsInState(UploadState.ACTIVE)) {
            if (moment.isAfter(session.expiresAt)) {
                runCatching { storage.cancelMultipart(session.providerUploadId, session.objectKey) }
                runCatching { storage.delete(session.objectKey) }
                repository.release(session.ownerId, session.id, session.expectedSize, moment)
                repository.saveSession(session.copy(state = UploadState.EXPIRED, updatedAt = moment))
                expired += 1
            }
        }
        var reconciled = 0
        var failed = 0
        for (session in repository.sessionsInState(UploadState.VERIFYING)) {
            val result = runCatching { uploads.complete(session.ownerId, session.id) }
            if (result.isSuccess) reconciled += 1 else failed += 1
        }
        val downloads = repository.deleteDownloadSessionsBefore(moment)
        return CleanupReport(expired, reconciled, failed, downloads)
    }

    /** Storage sessions older than the policy limit are reported, never deleted blindly. */
    fun staleSessions(): Int = repository.sessionsInState(UploadState.ACTIVE)
        .count { now().isAfter(it.expiresAt.plus(policy.uploadSessionTtl)) }
}
