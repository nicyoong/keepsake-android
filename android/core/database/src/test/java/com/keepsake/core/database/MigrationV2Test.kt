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
class MigrationV2Test {

    private val helper = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(V1_JOB_TABLE)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build(),
    )
    private val db = helper.writableDatabase
    @After
    fun tearDown() = db.close()

    @Test
    fun `version 1 jobs gain the processing columns`() {
        KeepsakeMigrations.MIGRATION_1_2.migrate(db)
        val columns = db.query("PRAGMA table_info(processing_jobs)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
            }
        }
        listOf("stage", "startedAt", "completedAt", "errorCategory", "recoverable").forEach {
            assertTrue("missing $it", it in columns)
        }
    }
}

private const val V1_JOB_TABLE =
    "CREATE TABLE processing_jobs (id TEXT NOT NULL PRIMARY KEY, documentId TEXT NOT NULL, " +
        "jobType TEXT NOT NULL, status TEXT NOT NULL, attemptCount INTEGER NOT NULL, " +
        "maxAttempts INTEGER NOT NULL, lastError TEXT, createdAt INTEGER NOT NULL, " +
        "updatedAt INTEGER NOT NULL)"
