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
internal class MigrationV11Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE documents (id TEXT NOT NULL PRIMARY KEY, deletedAt INTEGER)",
                    )
                    db.execSQL(
                        "CREATE TABLE entities (id TEXT NOT NULL PRIMARY KEY, entityType TEXT NOT NULL)",
                    )
                    db.execSQL(
                        "CREATE TABLE relationships (id TEXT NOT NULL PRIMARY KEY, " +
                            "sourceEntityId TEXT NOT NULL, targetEntityId TEXT NOT NULL, " +
                            "documentId TEXT NOT NULL, relationType TEXT NOT NULL, " +
                            "confidence REAL NOT NULL, createdAt INTEGER NOT NULL, " +
                            "updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, " +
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
    fun `the graph tables replace the legacy relation table`() {
        db.execSQL("INSERT INTO documents VALUES ('d1', NULL)")
        db.execSQL("INSERT INTO entities VALUES ('e1', 'PERSON')")
        db.execSQL("INSERT INTO entities VALUES ('e2', 'ORG')")
        db.execSQL(
            "INSERT INTO relationships VALUES ('r1', 'e1', 'e2', 'd1', 'works_at', 0.7, 1, 1, 'LOCAL', 1)",
        )

        KeepsakeMigrations.MIGRATION_10_11.migrate(db)

        assertEquals(0, count("SELECT COUNT(*) FROM sqlite_master WHERE name = 'relationships'"))
        listOf("graph_relationships", "entity_aliases", "entity_merges", "graph_audit")
            .forEach { table ->
                assertEquals("missing $table", 1, count("SELECT COUNT(*) FROM sqlite_master WHERE name = '$table'"))
            }
        assertEquals(
            1,
            count(
                "SELECT COUNT(*) FROM graph_relationships WHERE id = 'r1' " +
                    "AND sourceNodeType = 'PERSON' AND targetNodeType = 'ORGANIZATION' " +
                    "AND relationType = 'EMPLOYED_BY' AND documentId = 'd1'",
            ),
        )
        assertTrue(
            indexes("graph_relationships").contains(
                "index_graph_relationships_sourceNodeId_targetNodeId_relationType",
            ),
        )
    }

    @Test
    fun `an unknown legacy relation type keeps its evidence and endpoint types`() {
        db.execSQL("INSERT INTO documents VALUES ('d1', NULL)")
        db.execSQL("INSERT INTO entities VALUES ('e1', 'GENERIC')")
        db.execSQL("INSERT INTO entities VALUES ('e2', 'PRODUCT')")
        db.execSQL(
            "INSERT INTO relationships VALUES ('r1', 'e1', 'e2', 'd1', 'custom_link', 0.4, 1, 1, 'LOCAL', 1)",
        )

        KeepsakeMigrations.MIGRATION_10_11.migrate(db)

        assertEquals(
            1,
            count(
                "SELECT COUNT(*) FROM graph_relationships WHERE relationType = 'CUSTOM_LINK' " +
                    "AND sourceNodeType = 'CUSTOM' AND targetNodeType = 'PRODUCT' " +
                    "AND confidence = 0.4",
            ),
        )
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
