package com.keepsake.server.domain.storage

import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Lifecycle of a document binary. The server stores only the states it can observe:
 * UPLOAD_PENDING, UPLOADING, VERIFYING, AVAILABLE, FAILED, CANCELLED and
 * DELETION_PENDING. The download states exist so an Android client can map its local
 * transfer state with the same names. [canTransitionTo] rejects every other move.
 */
enum class DocumentState {
    LOCAL_ONLY,
    UPLOAD_PENDING,
    UPLOADING,
    VERIFYING,
    AVAILABLE,
    DOWNLOAD_PENDING,
    DOWNLOADING,
    VERIFIED,
    FAILED,
    CANCELLED,
    DELETION_PENDING;

    fun canTransitionTo(next: DocumentState): Boolean = next in allowed[this].orEmpty()

    companion object {
        private val allowed: Map<DocumentState, Set<DocumentState>> = mapOf(
            LOCAL_ONLY to setOf(UPLOAD_PENDING, CANCELLED),
            UPLOAD_PENDING to setOf(UPLOADING, FAILED, CANCELLED),
            UPLOADING to setOf(VERIFYING, FAILED, CANCELLED),
            VERIFYING to setOf(AVAILABLE, FAILED),
            AVAILABLE to setOf(DOWNLOAD_PENDING, DELETION_PENDING),
            DOWNLOAD_PENDING to setOf(DOWNLOADING, AVAILABLE, FAILED),
            DOWNLOADING to setOf(VERIFIED, AVAILABLE, FAILED),
            VERIFIED to setOf(AVAILABLE, DELETION_PENDING),
            FAILED to setOf(UPLOAD_PENDING, CANCELLED, DELETION_PENDING),
            CANCELLED to setOf(UPLOAD_PENDING, DELETION_PENDING),
            DELETION_PENDING to emptySet(),
        )

        fun requireTransition(from: DocumentState, to: DocumentState) {
            if (!from.canTransitionTo(to)) {
                throw InvalidStateTransitionException(from, to)
            }
