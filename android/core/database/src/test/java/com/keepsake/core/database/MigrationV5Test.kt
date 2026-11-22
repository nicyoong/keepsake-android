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
class MigrationV5Test {
    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(
            ApplicationProvider.getApplicationContext<Context>(),
        )
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build(),
    ).writableDatabase

    @After
    fun tearDown() = db.close()

    @Test
    fun `the field table and its unique occurrence index exist`() {
        KeepsakeMigrations.MIGRATION_4_5.migrate(db)
        val count = db.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE name IN " +
                "('extracted_fields','index_extracted_fields_documentId_fieldName_sequence')",
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertEquals(2, count)
    }
}
