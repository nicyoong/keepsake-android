package com.keepsake.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class MigrationV12Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    listOf("documents", "entities", "events", "graph_relationships").forEach { table ->
                        db.execSQL("CREATE TABLE $table (id TEXT NOT NULL PRIMARY KEY)")
                    }
                    db.execSQL(
                        "CREATE TABLE sync_operations (id TEXT NOT NULL PRIMARY KEY, createdAt INTEGER NOT NULL)",
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build(),
    ).writableDatabase

    @After
    fun tearDown() = db.close()

    @Test
    fun `the state, conflict and device tables exist`() {
        KeepsakeMigrations.MIGRATION_11_12.migrate(db)
        listOf("sync_state", "sync_conflicts", "device_registrations").forEach { table ->
            assertEquals("missing $table", 1, count("SELECT COUNT(*) FROM sqlite_master WHERE name = '$table'"))
        }
    }

    private fun count(sql: String): Int = db.query(sql).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }
}
