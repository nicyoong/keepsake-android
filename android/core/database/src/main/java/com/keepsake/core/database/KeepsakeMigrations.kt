package com.keepsake.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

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

    /** Prompt 09 stores one reviewed field per document, name and occurrence. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `extracted_fields` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `fieldName` TEXT NOT NULL, " +
                    "`label` TEXT NOT NULL, `sequence` INTEGER NOT NULL, `value` TEXT NOT NULL, " +
                    "`normalizedValue` TEXT NOT NULL, `currency` TEXT, `confidence` TEXT NOT NULL, " +
                    "`method` TEXT NOT NULL, `status` TEXT NOT NULL, `pageNumber` INTEGER, " +
                    "`chunkId` TEXT, `startOffset` INTEGER, `endOffset` INTEGER, " +
                    "`evidenceText` TEXT, `extractionVersion` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES " +
                    "`documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extracted_fields_documentId_fieldName_sequence` " +
                    "ON `extracted_fields` (`documentId`, `fieldName`, `sequence`)",
            )
        }
    }

    /** Prompt 09 records every analysis attempt with its versions and counts. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `extraction_runs` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `extractionVersion` INTEGER NOT NULL, " +
                    "`extractorVersion` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                    "`fieldCount` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, " +
                    "`entityCount` INTEGER NOT NULL, `errorCategory` TEXT, " +
                    "`startedAt` INTEGER NOT NULL, `completedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES " +
                    "`documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extraction_runs_documentId_extractionVersion` " +
                    "ON `extraction_runs` (`documentId`, `extractionVersion`)",
            )
        }
    }

    /** Prompt 09 gives events their meaning, confidence and evidence. */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE events ADD COLUMN eventType TEXT")
            db.execSQL("ALTER TABLE events ADD COLUMN confidence TEXT")
            db.execSQL(
                "ALTER TABLE events ADD COLUMN verificationStatus TEXT NOT NULL DEFAULT 'UNVERIFIED'",
            )
            listOf(
                "evidencePage INTEGER", "evidenceChunkId TEXT", "evidenceStart INTEGER",
                "evidenceEnd INTEGER", "evidenceText TEXT", "extractionVersion INTEGER",
            ).forEach { db.execSQL("ALTER TABLE events ADD COLUMN $it") }
        }
    }

    /** Prompt 10 adds the FTS5 search index and fills it from stored text. */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SearchIndexSchema.createAndPopulate(db)
        }

        override fun migrate(connection: SQLiteConnection) {
            SearchIndexSchema.createAndPopulate(connection)
        }
    }

    /** Prompt 10 adds the local, bounded search history table. */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`id` TEXT NOT NULL, " +
                    "`query` TEXT NOT NULL, `normalizedQuery` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_search_history_normalizedQuery` " +
                    "ON `search_history` (`normalizedQuery`)",
            )
        }

        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`id` TEXT NOT NULL, " +
                    "`query` TEXT NOT NULL, `normalizedQuery` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            connection.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_search_history_normalizedQuery` " +
                    "ON `search_history` (`normalizedQuery`)",
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
        MIGRATION_7_8, MIGRATION_8_9,
    )
}
