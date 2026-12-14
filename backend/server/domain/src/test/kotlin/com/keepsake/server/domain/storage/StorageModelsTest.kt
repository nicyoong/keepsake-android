package com.keepsake.server.domain.storage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StorageModelsTest {

    @Test
    fun uploadStatesFollowTheDeclaredPath() {
        assertTrue(DocumentState.LOCAL_ONLY.canTransitionTo(DocumentState.UPLOAD_PENDING))
        assertTrue(DocumentState.UPLOAD_PENDING.canTransitionTo(DocumentState.UPLOADING))
        assertTrue(DocumentState.UPLOADING.canTransitionTo(DocumentState.VERIFYING))
        assertTrue(DocumentState.VERIFYING.canTransitionTo(DocumentState.AVAILABLE))
        assertTrue(DocumentState.AVAILABLE.canTransitionTo(DocumentState.DELETION_PENDING))
    }

    @Test
    fun aVerificationCannotJumpStraightToAvailable() {
        assertFalse(DocumentState.UPLOAD_PENDING.canTransitionTo(DocumentState.AVAILABLE))
        assertFalse(DocumentState.CANCELLED.canTransitionTo(DocumentState.VERIFIED))
        assertThrows(InvalidStateTransitionException::class.java) {
            DocumentState.requireTransition(DocumentState.UPLOADING, DocumentState.AVAILABLE)
        }
    }

    @Test
    fun deletionIsTerminal() {
        assertTrue(DocumentState.DELETION_PENDING.let { state ->
            DocumentState.values().none { state.canTransitionTo(it) }
        })
    }

    @Test
    fun anInvalidMoveKeepsBothStates() {
        val failure = assertThrows(InvalidStateTransitionException::class.java) {
            DocumentState.requireTransition(DocumentState.DELETION_PENDING, DocumentState.AVAILABLE)
        }
        assertEquals(DocumentState.DELETION_PENDING, failure.from)
        assertEquals(DocumentState.AVAILABLE, failure.to)
    }

    @Test
    fun aVersionIsAvailableOnlyWhenItIsLive() {
        val version = DocumentVersion(
            id = java.util.UUID.randomUUID(), documentId = java.util.UUID.randomUUID(),
            ownerId = java.util.UUID.randomUUID(), versionNumber = 1, objectKey = "key",
            storageProvider = "file", originalFilename = "lease.pdf", mimeType = "application/pdf",
            fileSize = 1, sha256 = "a".repeat(64), encryptionAlgorithm = "AES-256-GCM",
            state = DocumentState.AVAILABLE, deviceId = null, createdAt = java.time.Instant.EPOCH,
        )
        assertTrue(version.isAvailable)
        assertFalse(version.copy(state = DocumentState.FAILED).isAvailable)
        assertFalse(version.copy(deletedAt = java.time.Instant.EPOCH).isAvailable)
    }

    @Test
    fun availableBytesNeverGoesNegative() {
        val quota = StorageQuota(ownerId = java.util.UUID.randomUUID(), maxBytes = 10, usedBytes = 9, reservedBytes = 5)
        assertEquals(0L, quota.availableBytes)
        assertEquals(5L, quota.copy(usedBytes = 2, reservedBytes = 3).availableBytes)
    }

    @Test
    fun partCountRoundsUp() {
        val policy = StoragePolicy(partSize = 5, maxParts = 10)
        assertTrue(policy.partsFor(1) == 1)
        assertTrue(policy.partsFor(5) == 1)
        assertTrue(policy.partsFor(6) == 2)
    }
}
