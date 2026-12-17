package com.keepsake.core.database
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Test
class AssistantMigrationTest {
    private fun count(connection: SQLiteConnection, table: String) =
        connection.prepare("SELECT COUNT(*) FROM $table").use { it.step(); it.getInt(0) }
    @Test
    fun `schema 17 migrations create assistant tables without touching existing data`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.execSQL("PRAGMA foreign_keys = ON")
        KeepsakeMigrations.MIGRATION_15_16.migrate(connection)
        KeepsakeMigrations.MIGRATION_16_17.migrate(connection)
        for (table in listOf("assistant_conversations", "assistant_messages", "assistant_citations", "assistant_feedback", "assistant_executions", "assistant_policies", "assistant_embeddings")) {
            assertEquals(0, count(connection, table))
        }
        connection.execSQL("INSERT INTO assistant_conversations VALUES ('c1', 'acct-a', 'Policy', 1, 1, NULL, NULL)")
        connection.execSQL("INSERT INTO assistant_messages VALUES ('m1', 'c1', 'acct-a', 'USER', 'hello', 'COMPLETE', 1, 1, 'x', NULL)")
        connection.execSQL("DELETE FROM assistant_conversations WHERE id = 'c1'")
        assertEquals(0, count(connection, "assistant_messages"))
    }
}
