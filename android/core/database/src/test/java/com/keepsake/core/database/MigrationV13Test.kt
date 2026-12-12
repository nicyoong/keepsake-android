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
internal class MigrationV13Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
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
    fun `legacy rows receive a stable server identity`() {
        listOf("documents", "entities", "events", "graph_relationships").forEach { table ->
            db.execSQL("INSERT INTO $table (id) VALUES ('local-1')")
        }
        KeepsakeMigrations.MIGRATION_12_13.migrate(db)
        listOf("documents", "entities", "events", "graph_relationships").forEach { table ->
            assertEquals(1, count("SELECT COUNT(*) FROM $table WHERE syncId IS NOT NULL"))
            assertTrue(columns(table).containsAll(listOf("syncId", "serverVersion")))
        }
    }

    private fun columns(table: String): List<String> =
        db.query("PRAGMA table_info($table)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }

    private fun count(sql: String): Int = db.query(sql).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }
}
