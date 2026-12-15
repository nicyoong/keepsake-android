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

    /** Prompt 11 adds event sources, reminders and per category reminder policy. */
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE events ADD COLUMN category TEXT")
            db.execSQL("ALTER TABLE events ADD COLUMN endsOn TEXT")
            db.execSQL("ALTER TABLE events ADD COLUMN endAt INTEGER")
            db.execSQL("ALTER TABLE events ADD COLUMN allDay INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE events ADD COLUMN eventTimeZone TEXT")
            db.execSQL("ALTER TABLE events ADD COLUMN completedAt INTEGER")
            db.execSQL("ALTER TABLE events ADD COLUMN dismissedAt INTEGER")
            db.execSQL("ALTER TABLE events ADD COLUMN userCreated INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE events ADD COLUMN reminderLeadDays TEXT")
            listOf("category", "verificationStatus", "completedAt", "dismissedAt").forEach {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_$it` ON `events` (`$it`)")
            }
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `event_documents` (`eventId` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `role` TEXT NOT NULL, `pageNumber` INTEGER, " +
                    "`chunkId` TEXT, `startOffset` INTEGER, `endOffset` INTEGER, " +
                    "`evidenceText` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`eventId`, `documentId`, `role`), " +
                    "FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION " +
                    "ON DELETE CASCADE, FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_event_documents_documentId` " +
                    "ON `event_documents` (`documentId`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `reminders` (`id` TEXT NOT NULL, " +
                    "`eventId` TEXT NOT NULL, `triggerAt` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `state` TEXT NOT NULL, " +
                    "`notificationId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "`lastScheduledAt` INTEGER, `deliveredAt` INTEGER, `failureReason` TEXT, " +
                    "`updatedAt` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reminders_eventId` ON `reminders` (`eventId`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reminders_state_triggerAt` " +
                    "ON `reminders` (`state`, `triggerAt`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `reminder_policies` (`category` TEXT NOT NULL, " +
                    "`leadDays` TEXT NOT NULL, `enabled` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`category`))",
            )
        }
    }

    /** Prompt 12 replaces the entity only relation table with a graph relationship table. */
    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `graph_relationships` (`id` TEXT NOT NULL, " +
                    "`sourceNodeId` TEXT NOT NULL, `sourceNodeType` TEXT NOT NULL, " +
                    "`targetNodeId` TEXT NOT NULL, `targetNodeType` TEXT NOT NULL, " +
                    "`relationType` TEXT NOT NULL, `description` TEXT, `documentId` TEXT, " +
                    "`evidencePage` INTEGER, `evidenceChunkId` TEXT, `evidenceStart` INTEGER, " +
                    "`evidenceEnd` INTEGER, `evidenceQuote` TEXT, `confidence` REAL NOT NULL, " +
                    "`verificationStatus` TEXT NOT NULL, `extractionMethod` TEXT NOT NULL, " +
                    "`provenance` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, `syncStatus` TEXT NOT NULL, " +
                    "`version` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) " +
                    "REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            listOf(
                "sourceNodeId",
                "targetNodeId",
                "relationType",
                "documentId",
                "verificationStatus",
            ).forEach { column ->
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_graph_relationships_$column` " +
                        "ON `graph_relationships` (`$column`)",
                )
            }
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_graph_relationships_sourceNodeId_targetNodeId_relationType` " +
                    "ON `graph_relationships` (`sourceNodeId`, `targetNodeId`, `relationType`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `entity_aliases` (`id` TEXT NOT NULL, " +
                    "`entityId` TEXT NOT NULL, `alias` TEXT NOT NULL, " +
                    "`normalizedAlias` TEXT NOT NULL, `source` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`entityId`) " +
                    "REFERENCES `entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_entity_aliases_entityId` " +
                    "ON `entity_aliases` (`entityId`)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_entity_aliases_entityId_normalizedAlias` " +
                    "ON `entity_aliases` (`entityId`, `normalizedAlias`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_entity_aliases_normalizedAlias` " +
                    "ON `entity_aliases` (`normalizedAlias`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `entity_merges` (`id` TEXT NOT NULL, " +
                    "`sourceEntityId` TEXT NOT NULL, `targetEntityId` TEXT NOT NULL, " +
                    "`sourceType` TEXT NOT NULL, `sourceName` TEXT NOT NULL, " +
                    "`targetName` TEXT NOT NULL, `planJson` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `undoneAt` INTEGER, " +
                    "PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_entity_merges_targetEntityId` " +
                    "ON `entity_merges` (`targetEntityId`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_entity_merges_status` " +
                    "ON `entity_merges` (`status`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `graph_audit` (`id` TEXT NOT NULL, " +
                    "`action` TEXT NOT NULL, `entityType` TEXT NOT NULL, " +
                    "`entityId` TEXT NOT NULL, `detail` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))",
            )
            listOf("entityId", "action", "createdAt").forEach { column ->
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_graph_audit_$column` " +
                        "ON `graph_audit` (`$column`)",
                )
            }
            db.execSQL(
                "INSERT OR IGNORE INTO graph_relationships (id, sourceNodeId, " +
                    "sourceNodeType, targetNodeId, targetNodeType, relationType, documentId, " +
                    "confidence, verificationStatus, extractionMethod, provenance, createdAt, " +
                    "updatedAt, syncStatus, version) SELECT r.id, r.sourceEntityId, " +
                    "CASE COALESCE(s.entityType, 'CUSTOM') WHEN 'ORG' THEN 'ORGANIZATION' " +
                    "WHEN 'GENERIC' THEN 'CUSTOM' WHEN 'DATE' THEN 'CUSTOM' " +
                    "WHEN 'AMOUNT' THEN 'CUSTOM' ELSE COALESCE(s.entityType, 'CUSTOM') END, " +
                    "r.targetEntityId, CASE COALESCE(t.entityType, 'CUSTOM') " +
                    "WHEN 'ORG' THEN 'ORGANIZATION' WHEN 'GENERIC' THEN 'CUSTOM' " +
                    "WHEN 'DATE' THEN 'CUSTOM' WHEN 'AMOUNT' THEN 'CUSTOM' " +
                    "ELSE COALESCE(t.entityType, 'CUSTOM') END, " +
                    "CASE r.relationType WHEN 'works_at' THEN 'EMPLOYED_BY' " +
                    "ELSE UPPER(r.relationType) END, r.documentId, r.confidence, " +
                    "'MACHINE', 'RULE', 'MACHINE', r.createdAt, r.updatedAt, r.syncStatus, " +
                    "r.version FROM relationships r " +
                    "LEFT JOIN entities s ON s.id = r.sourceEntityId " +
                    "LEFT JOIN entities t ON t.id = r.targetEntityId",
            )
            db.execSQL("DROP TABLE IF EXISTS `relationships`")
        }
    }

    /** Prompt 14 adds the sync state, conflict review and device registration tables. */
    val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sync_state` (`id` INTEGER NOT NULL, `accountId` TEXT, " +
                    "`deviceId` TEXT, `deviceName` TEXT, `cursor` TEXT, `lastSuccessAt` INTEGER, " +
                    "`state` TEXT NOT NULL, `lastErrorCategory` TEXT, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sync_conflicts` (`id` TEXT NOT NULL, " +
                    "`resourceType` TEXT NOT NULL, `resourceId` TEXT NOT NULL, `localPayload` TEXT NOT NULL, " +
                    "`serverPayload` TEXT NOT NULL, `baseVersion` INTEGER NOT NULL, " +
                    "`serverVersion` INTEGER NOT NULL, `changedFields` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_sync_conflicts_status_createdAt` " +
                    "ON `sync_conflicts` (`status`, `createdAt`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_sync_conflicts_resourceType_resourceId` " +
                    "ON `sync_conflicts` (`resourceType`, `resourceId`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `device_registrations` (`id` TEXT NOT NULL, " +
                    "`accountId` TEXT NOT NULL, `name` TEXT NOT NULL, `platform` TEXT NOT NULL, " +
                    "`appVersion` TEXT NOT NULL, `registeredAt` INTEGER NOT NULL, " +
                    "`lastSyncAt` INTEGER, `active` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
        }
    }

    /** Prompt 14 adds a stable server identity and a base version to every synced row. */
    val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            listOf("documents", "entities", "events", "graph_relationships").forEach { table ->
                db.execSQL("ALTER TABLE $table ADD COLUMN syncId TEXT")
                db.execSQL("ALTER TABLE $table ADD COLUMN serverVersion INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE $table SET syncId = $SYNC_UUID WHERE syncId IS NULL")
            }
            listOf(
                "syncId TEXT", "payloadVersion INTEGER NOT NULL DEFAULT 1",
                "baseServerVersion INTEGER NOT NULL DEFAULT 0", "localSequence INTEGER NOT NULL DEFAULT 0",
                "deviceId TEXT NOT NULL DEFAULT ''", "lastAttemptAt INTEGER", "errorCategory TEXT",
            ).forEach { db.execSQL("ALTER TABLE sync_operations ADD COLUMN $it") }
        }
    }

    /** Prompt 15 adds the durable binary transfer and completed part tables. */
    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `local_transfers` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `direction` TEXT NOT NULL, `state` TEXT NOT NULL, " +
                    "`remoteDocumentId` TEXT NOT NULL, `versionNumber` INTEGER, `sessionId` TEXT, " +
                    "`filename` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `expectedSize` INTEGER NOT NULL, " +
                    "`sha256` TEXT NOT NULL, `partSize` INTEGER NOT NULL, " +
                    "`expectedParts` INTEGER NOT NULL, `bytesTransferred` INTEGER NOT NULL, " +
                    "`attemptCount` INTEGER NOT NULL, `lastError` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_local_transfers_documentId` " +
                    "ON `local_transfers` (`documentId`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_local_transfers_state_updatedAt` " +
                    "ON `local_transfers` (`state`, `updatedAt`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `transfer_parts` (`transferId` TEXT NOT NULL, " +
                    "`partNumber` INTEGER NOT NULL, `size` INTEGER NOT NULL, " +
                    "`sha256` TEXT NOT NULL, `etag` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`transferId`, `partNumber`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transfer_parts_transferId` " +
                    "ON `transfer_parts` (`transferId`)",
            )
        }
    }

    /** Prompt 16 stores cross document findings with both sides of every conflict. */
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) = createFindings { db.execSQL(it) }

        override fun migrate(connection: SQLiteConnection) =
            createFindings { connection.execSQL(it) }
    }

    private fun createFindings(exec: (String) -> Unit) {
        exec(
            "CREATE TABLE IF NOT EXISTS `reconciliation_findings` (`id` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, `fieldName` TEXT NOT NULL, `message` TEXT NOT NULL, " +
                "`leftDocumentId` TEXT NOT NULL, `leftFieldId` TEXT NOT NULL, " +
                "`leftValue` TEXT NOT NULL, `leftCurrency` TEXT, " +
                "`rightDocumentId` TEXT NOT NULL, `rightFieldId` TEXT NOT NULL, " +
                "`rightValue` TEXT NOT NULL, `rightCurrency` TEXT, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`leftDocumentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION " +
                "ON DELETE CASCADE, FOREIGN KEY(`rightDocumentId`) REFERENCES `documents`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        listOf("leftDocumentId", "rightDocumentId").forEach { column ->
            exec(
                "CREATE INDEX IF NOT EXISTS `index_reconciliation_findings_$column` " +
                    "ON `reconciliation_findings` (`$column`)",
            )
        }
    }

    private const val SYNC_UUID =
        "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || " +
            "substr(hex(randomblob(2)),2) || '-' || substr('89ab',abs(random()) % 4 + 1,1) || " +
            "substr(hex(randomblob(2)),2) || '-' || hex(randomblob(6)))"

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
        MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
        MIGRATION_13_14, MIGRATION_14_15,
    )
}
