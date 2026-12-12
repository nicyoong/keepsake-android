package com.keepsake.server.persistence.sync

import com.keepsake.server.domain.sync.SyncTransactions
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

/** Runs one operation, its change record and its idempotency row in one transaction. */
@Component
class JpaSyncTransactions(private val template: TransactionTemplate) : SyncTransactions {

    override fun <T> run(block: () -> T): T = checkNotNull(template.execute { block() })
}
