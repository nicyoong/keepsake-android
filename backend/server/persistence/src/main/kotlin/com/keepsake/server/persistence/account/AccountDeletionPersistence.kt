package com.keepsake.server.persistence.account

import com.keepsake.server.domain.account.AccountDeletionStore
import java.util.UUID
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/** Removes every owned row. Child tables cascade from documents and from the user row. */
@Component
class JdbcAccountDeletionStore(private val jdbc: JdbcTemplate) : AccountDeletionStore {
    override fun ownedObjectKeys(userId: UUID): List<String> =
        jdbc.queryForList("SELECT object_key FROM document_version WHERE owner_id = ?", String::class.java, userId)

    @Transactional
    override fun deleteOwnedData(userId: UUID) {
        jdbc.update("DELETE FROM relationships WHERE owner_id = ?", userId)
        jdbc.update("DELETE FROM events WHERE owner_id = ?", userId)
        jdbc.update("DELETE FROM entities WHERE owner_id = ?", userId)
        jdbc.update("DELETE FROM documents WHERE owner_id = ?", userId)
        jdbc.update("DELETE FROM users WHERE id = ?", userId)
    }
}
