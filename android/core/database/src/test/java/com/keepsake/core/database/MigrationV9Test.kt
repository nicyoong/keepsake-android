package com.keepsake.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationV9Test {

    @Test
    fun `the migration creates the history table and its unique index`() {
        val connection = BundledSQLiteDriver().open(":memory:")

        KeepsakeMigrations.MIGRATION_8_9.migrate(connection)

        assertEquals(1, count(connection, "SELECT COUNT(*) FROM sqlite_master WHERE name = 'search_history'"))
        connection.execSQL(
            "INSERT INTO search_history VALUES ('h1', 'acme', 'acme', 1000)",
        )
        assertEquals(1, count(connection, "SELECT COUNT(*) FROM search_history"))
    }

    @Test
    fun `the normalized query is unique`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        KeepsakeMigrations.MIGRATION_8_9.migrate(connection)
        connection.execSQL("INSERT INTO search_history VALUES ('h1', 'acme', 'acme', 1000)")

        val failed = runCatching {
            connection.execSQL("INSERT INTO search_history VALUES ('h2', 'ACME', 'acme', 2000)")
        }.isFailure

        assertTrue(failed)
    }

    private fun count(connection: SQLiteConnection, sql: String): Int =
        connection.prepare(sql).use { statement ->
            statement.step()
            statement.getInt(0)
        }
}
