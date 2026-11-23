package com.keepsake.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class MigrationV10Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE documents (id TEXT NOT NULL PRIMARY KEY, deletedAt INTEGER)",
                    )
                    db.execSQL(
                        "CREATE TABLE events (id TEXT NOT NULL PRIMARY KEY, documentId TEXT, " +
                            "title TEXT NOT NULL, eventDate TEXT, startAt INTEGER, " +
                            "verificationStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
                            "version INTEGER NOT NULL)",
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                    Unit
            })
            .build(),
    ).writableDatabase

    @After
    fun tearDown() = db.close()

    @Test
    fun `events gain timeline and verification columns with their indexes`() {
        KeepsakeMigrations.MIGRATION_9_10.migrate(db)

        val columns = columns("events")
        listOf(
            "category", "endsOn", "endAt", "allDay", "eventTimeZone", "completedAt",
            "dismissedAt", "userCreated", "reminderLeadDays",
        ).forEach { column -> assertTrue("missing $column", column in columns) }
        assertTrue(indexes("events").containsAll(listOf("index_events_category", "index_events_completedAt")))
    }

    @Test
    fun `event links, reminders and policies are created`() {
        KeepsakeMigrations.MIGRATION_9_10.migrate(db)

        listOf("event_documents", "reminders", "reminder_policies").forEach { table ->
            assertEquals("missing $table", 1, count("SELECT COUNT(*) FROM sqlite_master WHERE name = '$table'"))
        }
        assertTrue(indexes("reminders").contains("index_reminders_state_triggerAt"))
    }

    @Test
    fun `existing events keep a date only value and become all day`() {
        db.execSQL("INSERT INTO events VALUES ('e1', NULL, 'Rent', '2026-04-01', NULL, 'MACHINE', 1, 1)")

        KeepsakeMigrations.MIGRATION_9_10.migrate(db)

        assertEquals(1, count("SELECT COUNT(*) FROM events WHERE eventDate = '2026-04-01' AND allDay = 1"))
    }

    private fun columns(table: String): List<String> =
        db.query("PRAGMA table_info($table)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }

    private fun indexes(table: String): List<String> =
        db.query("PRAGMA index_list($table)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }

    private fun count(sql: String): Int = db.query(sql).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }
}
