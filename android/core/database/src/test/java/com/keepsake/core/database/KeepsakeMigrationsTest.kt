package com.keepsake.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepsakeMigrationsTest {

    @Test
    fun `migration steps are ordered and unique`() {
        val steps = KeepsakeMigrations.ALL.map { it.startVersion to it.endVersion }
        assertEquals(steps.distinct(), steps)
        assertTrue(steps.all { it.first < it.second })
    }

    @Test
    fun `every installed version has a forward path`() {
        val starts = KeepsakeMigrations.ALL.map { it.startVersion }
        (1 until AppDatabase.VERSION).forEach { version ->
            assertTrue("missing migration from version $version", version in starts)
        }
    }

    @Test
    fun `database name and version are stable`() {
        assertEquals("keepsake.db", AppDatabase.NAME)
        assertTrue(AppDatabase.VERSION >= 1)
    }

    @Test
    fun `every migration supports the bundled sqlite driver`() {
        KeepsakeMigrations.ALL.forEach { migration ->
            val declared = migration.javaClass
                .getMethod("migrate", SQLiteConnection::class.java)
                .declaringClass
            assertNotEquals(
                "migration ${migration.startVersion} to ${migration.endVersion} misses the driver path",
                Migration::class.java,
                declared,
            )
        }
    }

    @Test
    fun `an old migration runs on the bundled sqlite driver`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.execSQL("CREATE TABLE processing_jobs (id TEXT NOT NULL PRIMARY KEY)")
        KeepsakeMigrations.MIGRATION_1_2.migrate(connection)
        val columns = mutableListOf<String>()
        connection.prepare("PRAGMA table_info(processing_jobs)").use { statement ->
            while (statement.step()) columns += statement.getText(1)
        }
        assertTrue(columns.containsAll(listOf("stage", "startedAt", "completedAt", "errorCategory", "recoverable")))
        connection.close()
    }
}
