package com.keepsake.server.domain.account

import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.ServiceUnavailableException
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import com.keepsake.server.domain.storage.StorageProvider
import java.time.Instant
import java.util.UUID
interface AccountDeletionStore {
    fun ownedObjectKeys(userId: UUID): List<String>
    fun deleteOwnedData(userId: UUID)
}
class AccountDeletionService(
    private val users: UserRepository,
    private val store: AccountDeletionStore,
    private val storage: StorageProvider,
    private val audit: AuditTrail = NoopAuditTrail,
) {
    fun delete(userId: UUID, now: Instant = Instant.now(), correlationId: String? = null) {
        users.findById(userId) ?: throw NotFoundException("ACCOUNT_NOT_FOUND", "Account not found")
        try {
            store.ownedObjectKeys(userId).forEach { storage.delete(it) }
        } catch (failure: Exception) {
            throw ServiceUnavailableException("DELETION_INCOMPLETE", "Stored objects could not be deleted, try again")
        }
        store.deleteOwnedData(userId)
        audit.record(SecurityAuditEvent(accountId = userId, actorId = userId, action = "ACCOUNT_DELETED", resourceType = "ACCOUNT", resourceId = userId.toString(), correlationId = correlationId, occurredAt = now))
    }
}
