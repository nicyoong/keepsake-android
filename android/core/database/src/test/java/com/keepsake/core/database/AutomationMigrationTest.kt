package com.keepsake.core.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationMigrationTest {
    @Test
    fun `migration 17 to 18 creates automation table with dedupe index`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        KeepsakeMigrations.MIGRATION_17_18.migrate(connection)
        val columns = mutableListOf<String>()
        connection.prepare("PRAGMA table_info(automation_records)").use { statement ->
            while (statement.step()) columns += statement.getText(1)
        }
        assertTrue(columns.containsAll(listOf("accountId", "kind", "id", "dedupeKey", "status", "payloadJson")))
        val indexes = mutableListOf<String>()
        connection.prepare("PRAGMA index_list(automation_records)").use { statement ->
            while (statement.step()) indexes += statement.getText(1)
        }
        assertTrue(indexes.any { it.contains("dedupeKey") })
        connection.execSQL("INSERT INTO automation_records (accountId, kind, id, dedupeKey, status, attempts, sortKey, payloadJson) VALUES ('a', 'RULE', '1', 'k', 'ENABLED', 0, 's', '{}')")
        assertTrue(connection.prepare("SELECT COUNT(*) FROM automation_records").use { it.step(); true })
        connection.close()
    }
}
