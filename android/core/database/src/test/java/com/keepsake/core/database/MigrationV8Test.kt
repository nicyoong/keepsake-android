package com.keepsake.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs the FTS5 migration on the same bundled SQLite build the app uses. The v7
 * tables are created with the columns the migration reads, then the migration
 * must create the index, fill it from existing chunks and leave canonical rows
 * untouched.
 */
class MigrationV8Test {

    private fun connection(): SQLiteConnection = BundledSQLiteDriver().open(":memory:").apply {
        execSQL(
            "CREATE TABLE documents (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
                "title TEXT NOT NULL, createdAt INTEGER NOT NULL, deletedAt INTEGER)",
        )
        execSQL(
            "CREATE TABLE text_chunks (id TEXT NOT NULL PRIMARY KEY, documentId TEXT NOT NULL, " +
                "seq INTEGER NOT NULL, page INTEGER, section TEXT, text TEXT NOT NULL, " +
                "charStart INTEGER NOT NULL, charEnd INTEGER NOT NULL, embeddingModel TEXT, " +
                "createdAt INTEGER NOT NULL)",
        )
        execSQL("INSERT INTO documents VALUES ('d1', 'lease.pdf', 'Lease', 1000, NULL)")
        execSQL(
            "INSERT INTO text_chunks VALUES ('c1', 'd1', 1, 2, NULL, 'Acme lease terms.', 0, 17, NULL, 1000)",
        )
        execSQL(
            "INSERT INTO text_chunks VALUES ('c2', 'd1', 2, 3, NULL, 'Acme renewal date.', 0, 18, NULL, 1000)",
        )
    }

    @Test
    fun `the migration fills the index from existing chunks`() {
        val connection = connection()

        KeepsakeMigrations.MIGRATION_7_8.migrate(connection)

        assertEquals(5, count(connection, "SELECT COUNT(*) FROM search_index"))
        assertEquals(2, count(connection, "SELECT COUNT(*) FROM search_index WHERE search_index MATCH 'acme'"))
        assertEquals(1, count(connection, "SELECT COUNT(*) FROM search_index WHERE search_index MATCH 'renewal'"))
    }

    @Test
    fun `existing page numbers survive the migration`() {
        val connection = connection()

        KeepsakeMigrations.MIGRATION_7_8.migrate(connection)

        val pages = connection.prepare(
            "SELECT page FROM search_index WHERE search_index MATCH 'renewal'",
        ).use { statement ->
            statement.step()
            statement.getLong(0)
        }
        assertEquals(3L, pages)
    }

    @Test
    fun `the migration keeps canonical rows and creates the key table`() {
        val connection = connection()

        KeepsakeMigrations.MIGRATION_7_8.migrate(connection)

        assertEquals(2, count(connection, "SELECT COUNT(*) FROM text_chunks"))
        assertEquals(1, count(connection, "SELECT COUNT(*) FROM documents"))
        assertEquals(5, count(connection, "SELECT COUNT(*) FROM search_index_keys"))
        assertTrue(
            count(connection, "SELECT COUNT(*) FROM sqlite_master WHERE name = 'search_index'") == 1,
        )
    }

    private fun count(connection: SQLiteConnection, sql: String): Int =
        connection.prepare(sql).use { statement ->
            statement.step()
            statement.getInt(0)
        }
}
