package com.keepsake.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationV14Test {
    @Test
    fun `findings keep both sides and follow their documents`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.execSQL("PRAGMA foreign_keys = ON")
        KeepsakeMigrations.MIGRATION_14_15.migrate(connection)
        connection.execSQL("CREATE TABLE documents (id TEXT NOT NULL PRIMARY KEY)")
        connection.execSQL("INSERT INTO documents (id) VALUES ('a'), ('b')")
        connection.execSQL(
            "INSERT INTO reconciliation_findings VALUES ('f', 'CONFLICTING_AMOUNT', " +
                "'total_amount', 'differs', 'a', 'a:f', '120.00', 'EUR', " +
                "'b', 'b:f', '130.00', 'EUR', 5)",
        )
        assertEquals(1, count(connection))
        connection.execSQL("DELETE FROM documents WHERE id = 'a'")
        assertEquals(0, count(connection))
    }

    private fun count(connection: SQLiteConnection): Int =
        connection.prepare("SELECT COUNT(*) FROM reconciliation_findings").use { statement ->
            statement.step()
            statement.getInt(0)
        }
}
