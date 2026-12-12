package com.keepsake.server.domain.storage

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
    fun partCountRoundsUp() {
        val policy = StoragePolicy(partSize = 5, maxParts = 10)
        assertTrue(policy.partsFor(1) == 1)
        assertTrue(policy.partsFor(5) == 1)
        assertTrue(policy.partsFor(6) == 2)
    }
}
