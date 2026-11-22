package com.keepsake.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationV7Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE events (id TEXT NOT NULL PRIMARY KEY, documentId TEXT, " +
                            "entityId TEXT, title TEXT NOT NULL, description TEXT, eventDate TEXT, " +
                            "startAt INTEGER, location TEXT, createdAt INTEGER NOT NULL, " +
                            "updatedAt INTEGER NOT NULL, deletedAt INTEGER, syncStatus TEXT NOT NULL, " +
                            "version INTEGER NOT NULL)",
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build(),
    ).writableDatabase

    @After
    fun tearDown() = db.close()

    @Test
    fun `events gain type confidence and evidence columns`() {
        KeepsakeMigrations.MIGRATION_6_7.migrate(db)
        val columns = db.query("PRAGMA table_info(events)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }
        listOf(
            "eventType", "confidence", "verificationStatus", "evidencePage",
            "evidenceChunkId", "evidenceStart", "evidenceEnd", "evidenceText",
            "extractionVersion",
        ).forEach { column -> assertTrue("missing $column", column in columns) }
    }
}
