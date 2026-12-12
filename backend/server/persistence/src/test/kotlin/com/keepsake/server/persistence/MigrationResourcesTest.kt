package com.keepsake.server.persistence

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * A database free guard for the migration file. The real execution test needs Docker;
 * this test catches a missing file, a missing table or a missing constraint early.
 */
class MigrationResourcesTest {

    private val sql: String = checkNotNull(javaClass.getResource("/db/migration/V1__init.sql"))
        .readText()

    @Test
    fun migrationDefinesTheFoundationTables() {
        listOf("users", "refresh_tokens", "documents", "entities", "events", "relationships")
            .forEach { table ->
                assertTrue(sql.contains("CREATE TABLE $table"), "missing table $table")
            }
    }

    @Test
    fun migrationEnforcesOwnershipAndUniqueness() {
        assertTrue(sql.contains("uq_users_normalized_email"))
        assertTrue(sql.contains("uq_documents_owner_client"))
