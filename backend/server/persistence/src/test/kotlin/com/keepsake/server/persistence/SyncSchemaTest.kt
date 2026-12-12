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

    @Test
    fun aRelationshipDeleteKeepsTheRowButFreesTheEdge() {
        val sql = sql("V5__relationship_tombstones.sql")
        assertTrue(sql.contains("ADD COLUMN deleted_at"))
        assertTrue(sql.contains("WHERE deleted_at IS NULL"))
    }

    @Test
    fun existingRowsBecomeTheFirstChangePage() {
        val sql = sql("V4__backfill_change_log.sql")
        listOf("DOCUMENT", "ENTITY", "EVENT", "RELATIONSHIP").forEach {
            assertTrue(sql.contains("'$it'"), "missing backfill for $it")
        }
        assertTrue(sql.contains("jsonb_build_object"))
    }

    @Test
    fun theChangeLogIsOrderedByASequencePerAccount() {
        val sql = sql("V3__change_log.sql")
        assertTrue(sql.contains("CREATE TABLE change_log"))
        assertTrue(sql.contains("sequence          BIGSERIAL PRIMARY KEY"))
        assertTrue(sql.contains("idx_change_log_owner_sequence"))
    }
}
