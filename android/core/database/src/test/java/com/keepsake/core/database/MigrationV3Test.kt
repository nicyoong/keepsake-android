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
class MigrationV3Test {

    private val db = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration
            .builder(ApplicationProvider.getApplicationContext<Context>())
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build(),
    ).writableDatabase
    @After
    fun tearDown() = db.close()

    @Test
    fun `the page table and its unique index are created`() {
        KeepsakeMigrations.MIGRATION_2_3.migrate(db)
        val names = db.query(
            "SELECT name FROM sqlite_master WHERE name IN " +
                "('extracted_pages','index_extracted_pages_documentId_pageNumber')",
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }
        assertEquals(
            setOf("extracted_pages", "index_extracted_pages_documentId_pageNumber"),
            names.toSet(),
        )
    }
}
