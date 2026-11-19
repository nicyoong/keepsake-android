package com.keepsake.core.database

import org.junit.Assert.assertEquals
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
}
