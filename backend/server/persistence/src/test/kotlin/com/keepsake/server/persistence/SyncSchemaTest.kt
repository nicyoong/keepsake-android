package com.keepsake.server.persistence

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** A database free guard for the sync schema resources. */
class SyncSchemaTest {
    private fun sql(name: String): String =
        checkNotNull(javaClass.getResource("/db/migration/$name")).readText()

    @Test
    fun devicesBelongToOneAccountAndAreIndexed() {
        val sql = sql("V2__sync_foundation.sql")
        assertTrue(sql.contains("CREATE TABLE devices"))
        assertTrue(sql.contains("account_id     UUID NOT NULL REFERENCES users (id)"))
        assertTrue(sql.contains("idx_devices_account"))
    }

    @Test
    fun anOperationIsUniquePerAccount() {
        val sql = sql("V2__sync_foundation.sql")
        assertTrue(sql.contains("CREATE TABLE processed_operations"))
        assertTrue(sql.contains("PRIMARY KEY (account_id, operation_id)"))
    }
}
