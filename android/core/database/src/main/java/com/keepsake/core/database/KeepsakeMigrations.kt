package com.keepsake.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Ordered list of migrations that carry an installed database to [AppDatabase.VERSION].
 *
 * Every schema bump adds one [Migration] here and one migration test. Entries are never
 * removed, and destructive migrations are never registered, so an upgrade can only run
 * forward.
 */
object KeepsakeMigrations {

    /** Prompt 08 adds the processing stage, timings, error category and recoverability. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE processing_jobs ADD COLUMN stage TEXT")
            db.execSQL("ALTER TABLE processing_jobs ADD COLUMN startedAt INTEGER")
            db.execSQL("ALTER TABLE processing_jobs ADD COLUMN completedAt INTEGER")
            db.execSQL("ALTER TABLE processing_jobs ADD COLUMN errorCategory TEXT")
            db.execSQL("ALTER TABLE processing_jobs ADD COLUMN recoverable INTEGER")
        }
    }

    /** Prompt 08 stores page level extraction output next to the chunks. */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `extracted_pages` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `pageNumber` INTEGER NOT NULL, " +
                    "`text` TEXT NOT NULL, `source` TEXT NOT NULL, `confidence` REAL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extracted_pages_documentId_pageNumber` " +
                    "ON `extracted_pages` (`documentId`, `pageNumber`)",
            )
        }
    }

    /** Prompt 09 stores the document classification and its review state. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `document_analysis` (`documentId` TEXT NOT NULL, " +
                    "`category` TEXT NOT NULL, `categoryConfidence` TEXT NOT NULL, " +
                    "`categoryMethod` TEXT NOT NULL, `categoryStatus` TEXT NOT NULL, " +
                    "`reviewRequired` INTEGER NOT NULL, `issuesJson` TEXT NOT NULL, " +
                    "`extractorVersion` TEXT NOT NULL, `extractionVersion` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`documentId`), FOREIGN KEY(`documentId`) REFERENCES " +
                    "`documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}
