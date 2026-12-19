package com.keepsake.server.domain.account

import com.keepsake.server.common.ServiceUnavailableException
import com.keepsake.server.domain.security.*
import com.keepsake.server.domain.storage.StorageProvider
import io.mockk.*
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AccountDeletionServiceTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val user = User(UUID.randomUUID(), "a@b.com", "a@b.com", "hash", "A", AccountStatus.ACTIVE, now, now)
    @Test
    fun objectsAreDeletedBeforeRowsAndTheDeletionIsAudited() {
        val users = mockk<UserRepository>(); val store = mockk<AccountDeletionStore>(relaxed = true); val storage = mockk<StorageProvider>(relaxed = true)
        every { users.findById(user.id) } returns user; every { store.ownedObjectKeys(user.id) } returns listOf("k1")
        val seen = mutableListOf<SecurityAuditEvent>()
        val audit = object : AuditTrail { override fun record(event: SecurityAuditEvent) { seen += event } }
        AccountDeletionService(users, store, storage, audit).delete(user.id, now, "corr-1")
        verifyOrder { storage.delete("k1"); store.deleteOwnedData(user.id) }
        assertEquals("ACCOUNT_DELETED", seen.single().action)
    }
    @Test
    fun aFailedObjectDeleteKeepsTheRowsForARetry() {
        val users = mockk<UserRepository>(); val store = mockk<AccountDeletionStore>(relaxed = true); val storage = mockk<StorageProvider>(relaxed = true)
        every { users.findById(user.id) } returns user; every { store.ownedObjectKeys(user.id) } returns listOf("k1")
        every { storage.delete("k1") } throws IllegalStateException("disk unavailable")
        assertThrows(ServiceUnavailableException::class.java) { AccountDeletionService(users, store, storage).delete(user.id) }
        verify(exactly = 0) { store.deleteOwnedData(any()) }
    }
}
