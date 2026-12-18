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

    /** Runs the same statements on the framework database and the bundled driver connection. */
    private abstract class SqlMigration(startVersion: Int, endVersion: Int) : Migration(startVersion, endVersion) {
        protected abstract fun statements(exec: (String) -> Unit)
        final override fun migrate(db: SupportSQLiteDatabase) = statements { db.execSQL(it) }
        final override fun migrate(connection: SQLiteConnection) = statements { connection.execSQL(it) }
    }

    /** adds the processing stage, timings, error category and recoverability. */
    val MIGRATION_1_2: Migration = object : SqlMigration(1, 2) {
        override fun statements(exec: (String) -> Unit) {
            exec("ALTER TABLE processing_jobs ADD COLUMN stage TEXT")
            exec("ALTER TABLE processing_jobs ADD COLUMN startedAt INTEGER")
            exec("ALTER TABLE processing_jobs ADD COLUMN completedAt INTEGER")
            exec("ALTER TABLE processing_jobs ADD COLUMN errorCategory TEXT")
            exec("ALTER TABLE processing_jobs ADD COLUMN recoverable INTEGER")
        }
    }

    /** stores page level extraction output next to the chunks. */
    val MIGRATION_2_3: Migration = object : SqlMigration(2, 3) {
        override fun statements(exec: (String) -> Unit) {
            exec(
                "CREATE TABLE IF NOT EXISTS `extracted_pages` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `pageNumber` INTEGER NOT NULL, " +
                    "`text` TEXT NOT NULL, `source` TEXT NOT NULL, `confidence` REAL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extracted_pages_documentId_pageNumber` " +
                    "ON `extracted_pages` (`documentId`, `pageNumber`)",
            )
        }
    }

    /** stores the document classification and its review state. */
    val MIGRATION_3_4: Migration = object : SqlMigration(3, 4) {
        override fun statements(exec: (String) -> Unit) {
            exec(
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

    /** stores one reviewed field per document, name and occurrence. */
    val MIGRATION_4_5: Migration = object : SqlMigration(4, 5) {
        override fun statements(exec: (String) -> Unit) {
            exec(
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
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extracted_fields_documentId_fieldName_sequence` " +
                    "ON `extracted_fields` (`documentId`, `fieldName`, `sequence`)",
            )
        }
    }

    /** records every analysis attempt with its versions and counts. */
    val MIGRATION_5_6: Migration = object : SqlMigration(5, 6) {
        override fun statements(exec: (String) -> Unit) {
            exec(
                "CREATE TABLE IF NOT EXISTS `extraction_runs` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `extractionVersion` INTEGER NOT NULL, " +
                    "`extractorVersion` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                    "`fieldCount` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, " +
                    "`entityCount` INTEGER NOT NULL, `errorCategory` TEXT, " +
                    "`startedAt` INTEGER NOT NULL, `completedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES " +
                    "`documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_extraction_runs_documentId_extractionVersion` " +
                    "ON `extraction_runs` (`documentId`, `extractionVersion`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_extraction_runs_documentId` " +
                    "ON `extraction_runs` (`documentId`)",
            )
        }
    }

    /** gives events their meaning, confidence and evidence. */
    val MIGRATION_6_7: Migration = object : SqlMigration(6, 7) {
        override fun statements(exec: (String) -> Unit) {
            exec("ALTER TABLE events ADD COLUMN eventType TEXT")
            exec("ALTER TABLE events ADD COLUMN confidence TEXT")
            exec(
                "ALTER TABLE events ADD COLUMN verificationStatus TEXT NOT NULL DEFAULT 'UNVERIFIED'",
            )
            listOf(
                "evidencePage INTEGER", "evidenceChunkId TEXT", "evidenceStart INTEGER",
                "evidenceEnd INTEGER", "evidenceText TEXT", "extractionVersion INTEGER",
            ).forEach { exec("ALTER TABLE events ADD COLUMN $it") }
        }
    }

    /** adds the FTS5 search index and fills it from stored text. */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SearchIndexSchema.createAndPopulate(db)
        }

        override fun migrate(connection: SQLiteConnection) {
            SearchIndexSchema.createAndPopulate(connection)
        }
    }

    /** adds the local, bounded search history table. */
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

    /** adds event sources, reminders and per category reminder policy. */
    val MIGRATION_9_10: Migration = object : SqlMigration(9, 10) {
        override fun statements(exec: (String) -> Unit) {
            exec("ALTER TABLE events ADD COLUMN category TEXT")
            exec("ALTER TABLE events ADD COLUMN endsOn TEXT")
            exec("ALTER TABLE events ADD COLUMN endAt INTEGER")
            exec("ALTER TABLE events ADD COLUMN allDay INTEGER NOT NULL DEFAULT 1")
            exec("ALTER TABLE events ADD COLUMN eventTimeZone TEXT")
            exec("ALTER TABLE events ADD COLUMN completedAt INTEGER")
            exec("ALTER TABLE events ADD COLUMN dismissedAt INTEGER")
            exec("ALTER TABLE events ADD COLUMN userCreated INTEGER NOT NULL DEFAULT 0")
            exec("ALTER TABLE events ADD COLUMN reminderLeadDays TEXT")
            listOf("category", "verificationStatus", "completedAt", "dismissedAt").forEach {
                exec("CREATE INDEX IF NOT EXISTS `index_events_$it` ON `events` (`$it`)")
            }
            exec(
                "CREATE TABLE IF NOT EXISTS `event_documents` (`eventId` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `role` TEXT NOT NULL, `pageNumber` INTEGER, " +
                    "`chunkId` TEXT, `startOffset` INTEGER, `endOffset` INTEGER, " +
                    "`evidenceText` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`eventId`, `documentId`, `role`), " +
                    "FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION " +
                    "ON DELETE CASCADE, FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_event_documents_documentId` " +
                    "ON `event_documents` (`documentId`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `reminders` (`id` TEXT NOT NULL, " +
                    "`eventId` TEXT NOT NULL, `triggerAt` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                    "`enabled` INTEGER NOT NULL, `state` TEXT NOT NULL, " +
                    "`notificationId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "`lastScheduledAt` INTEGER, `deliveredAt` INTEGER, `failureReason` TEXT, " +
                    "`updatedAt` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_reminders_eventId` ON `reminders` (`eventId`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_reminders_state_triggerAt` " +
                    "ON `reminders` (`state`, `triggerAt`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `reminder_policies` (`category` TEXT NOT NULL, " +
                    "`leadDays` TEXT NOT NULL, `enabled` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`category`))",
            )
        }
    }

    /** replaces the entity only relation table with a graph relationship table. */
    val MIGRATION_10_11: Migration = object : SqlMigration(10, 11) {
        override fun statements(exec: (String) -> Unit) {
            exec(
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
                exec(
                    "CREATE INDEX IF NOT EXISTS `index_graph_relationships_$column` " +
                        "ON `graph_relationships` (`$column`)",
                )
            }
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_graph_relationships_sourceNodeId_targetNodeId_relationType` " +
                    "ON `graph_relationships` (`sourceNodeId`, `targetNodeId`, `relationType`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `entity_aliases` (`id` TEXT NOT NULL, " +
                    "`entityId` TEXT NOT NULL, `alias` TEXT NOT NULL, " +
                    "`normalizedAlias` TEXT NOT NULL, `source` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`entityId`) " +
                    "REFERENCES `entities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_entity_aliases_entityId` " +
                    "ON `entity_aliases` (`entityId`)",
            )
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_entity_aliases_entityId_normalizedAlias` " +
                    "ON `entity_aliases` (`entityId`, `normalizedAlias`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_entity_aliases_normalizedAlias` " +
                    "ON `entity_aliases` (`normalizedAlias`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `entity_merges` (`id` TEXT NOT NULL, " +
                    "`sourceEntityId` TEXT NOT NULL, `targetEntityId` TEXT NOT NULL, " +
                    "`sourceType` TEXT NOT NULL, `sourceName` TEXT NOT NULL, " +
                    "`targetName` TEXT NOT NULL, `planJson` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `undoneAt` INTEGER, " +
                    "PRIMARY KEY(`id`))",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_entity_merges_targetEntityId` " +
                    "ON `entity_merges` (`targetEntityId`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_entity_merges_status` " +
                    "ON `entity_merges` (`status`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `graph_audit` (`id` TEXT NOT NULL, " +
                    "`action` TEXT NOT NULL, `entityType` TEXT NOT NULL, " +
                    "`entityId` TEXT NOT NULL, `detail` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))",
            )
            listOf("entityId", "action", "createdAt").forEach { column ->
                exec(
                    "CREATE INDEX IF NOT EXISTS `index_graph_audit_$column` " +
                        "ON `graph_audit` (`$column`)",
                )
            }
            exec(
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
            exec("DROP TABLE IF EXISTS `relationships`")
        }
    }

    /** adds the sync state, conflict review and device registration tables. */
    val MIGRATION_11_12: Migration = object : SqlMigration(11, 12) {
        override fun statements(exec: (String) -> Unit) {
            exec(
                "CREATE TABLE IF NOT EXISTS `sync_state` (`id` INTEGER NOT NULL, `accountId` TEXT, " +
                    "`deviceId` TEXT, `deviceName` TEXT, `cursor` TEXT, `lastSuccessAt` INTEGER, " +
                    "`state` TEXT NOT NULL, `lastErrorCategory` TEXT, PRIMARY KEY(`id`))",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `sync_conflicts` (`id` TEXT NOT NULL, " +
                    "`resourceType` TEXT NOT NULL, `resourceId` TEXT NOT NULL, `localPayload` TEXT NOT NULL, " +
                    "`serverPayload` TEXT NOT NULL, `baseVersion` INTEGER NOT NULL, " +
                    "`serverVersion` INTEGER NOT NULL, `changedFields` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_sync_conflicts_status_createdAt` " +
                    "ON `sync_conflicts` (`status`, `createdAt`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_sync_conflicts_resourceType_resourceId` " +
                    "ON `sync_conflicts` (`resourceType`, `resourceId`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `device_registrations` (`id` TEXT NOT NULL, " +
                    "`accountId` TEXT NOT NULL, `name` TEXT NOT NULL, `platform` TEXT NOT NULL, " +
                    "`appVersion` TEXT NOT NULL, `registeredAt` INTEGER NOT NULL, " +
                    "`lastSyncAt` INTEGER, `active` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
        }
    }

    /** adds a stable server identity and a base version to every synced row. */
    val MIGRATION_12_13: Migration = object : SqlMigration(12, 13) {
        override fun statements(exec: (String) -> Unit) {
            listOf("documents", "entities", "events", "graph_relationships").forEach { table ->
                exec("ALTER TABLE $table ADD COLUMN syncId TEXT")
                exec("ALTER TABLE $table ADD COLUMN serverVersion INTEGER NOT NULL DEFAULT 0")
                exec("UPDATE $table SET syncId = $SYNC_UUID WHERE syncId IS NULL")
            }
            listOf(
                "syncId TEXT", "payloadVersion INTEGER NOT NULL DEFAULT 1",
                "baseServerVersion INTEGER NOT NULL DEFAULT 0", "localSequence INTEGER NOT NULL DEFAULT 0",
                "deviceId TEXT NOT NULL DEFAULT ''", "lastAttemptAt INTEGER", "errorCategory TEXT",
            ).forEach { exec("ALTER TABLE sync_operations ADD COLUMN $it") }
        }
    }

    /** adds the durable binary transfer and completed part tables. */
    val MIGRATION_13_14: Migration = object : SqlMigration(13, 14) {
        override fun statements(exec: (String) -> Unit) {
            exec(
                "CREATE TABLE IF NOT EXISTS `local_transfers` (`id` TEXT NOT NULL, " +
                    "`documentId` TEXT NOT NULL, `direction` TEXT NOT NULL, `state` TEXT NOT NULL, " +
                    "`remoteDocumentId` TEXT NOT NULL, `versionNumber` INTEGER, `sessionId` TEXT, " +
                    "`filename` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `expectedSize` INTEGER NOT NULL, " +
                    "`sha256` TEXT NOT NULL, `partSize` INTEGER NOT NULL, " +
                    "`expectedParts` INTEGER NOT NULL, `bytesTransferred` INTEGER NOT NULL, " +
                    "`attemptCount` INTEGER NOT NULL, `lastError` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_local_transfers_documentId` " +
                    "ON `local_transfers` (`documentId`)",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_local_transfers_state_updatedAt` " +
                    "ON `local_transfers` (`state`, `updatedAt`)",
            )
            exec(
                "CREATE TABLE IF NOT EXISTS `transfer_parts` (`transferId` TEXT NOT NULL, " +
                    "`partNumber` INTEGER NOT NULL, `size` INTEGER NOT NULL, " +
                    "`sha256` TEXT NOT NULL, `etag` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`transferId`, `partNumber`))",
            )
            exec(
                "CREATE INDEX IF NOT EXISTS `index_transfer_parts_transferId` " +
                    "ON `transfer_parts` (`transferId`)",
            )
        }
    }

    /** stores cross document findings with both sides of every conflict. */
    val MIGRATION_14_15: Migration = object : SqlMigration(14, 15) {
        override fun statements(exec: (String) -> Unit) = createFindings(exec)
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

    /** adds account scoped assistant conversations, messages, citations and feedback. */
    val MIGRATION_15_16: Migration = object : SqlMigration(15, 16) {
        override fun statements(exec: (String) -> Unit) {
            exec("CREATE TABLE IF NOT EXISTS `assistant_conversations` (`id` TEXT NOT NULL, `accountId` TEXT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `summary` TEXT, `contextClearedAt` INTEGER, PRIMARY KEY(`id`))")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_conversations_accountId` ON `assistant_conversations` (`accountId`)")
            exec("CREATE TABLE IF NOT EXISTS `assistant_messages` (`id` TEXT NOT NULL, `conversationId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `role` TEXT NOT NULL, `text` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `clientMessageId` TEXT, `answerJson` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`conversationId`) REFERENCES `assistant_conversations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_messages_conversationId` ON `assistant_messages` (`conversationId`)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_messages_accountId` ON `assistant_messages` (`accountId`)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_messages_conversationId_clientMessageId` ON `assistant_messages` (`conversationId`, `clientMessageId`)")
            exec("CREATE TABLE IF NOT EXISTS `assistant_citations` (`id` TEXT NOT NULL, `messageId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `documentId` TEXT NOT NULL, `documentVersion` INTEGER NOT NULL, `pageNumber` INTEGER, `fieldId` TEXT, `evidenceId` TEXT, `snippet` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `sourceVerified` INTEGER NOT NULL, `documentTitle` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`messageId`) REFERENCES `assistant_messages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_citations_messageId` ON `assistant_citations` (`messageId`)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_citations_accountId` ON `assistant_citations` (`accountId`)")
            exec("CREATE TABLE IF NOT EXISTS `assistant_feedback` (`messageId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `rating` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`messageId`, `accountId`))")
        }
    }

    /** adds privacy policies, execution metrics and versioned embeddings. */
    val MIGRATION_16_17: Migration = object : SqlMigration(16, 17) {
        override fun statements(exec: (String) -> Unit) {
            exec("CREATE TABLE IF NOT EXISTS `assistant_executions` (`id` TEXT NOT NULL, `accountId` TEXT NOT NULL, `conversationId` TEXT NOT NULL, `messageId` TEXT NOT NULL, `intent` TEXT NOT NULL, `providerId` TEXT NOT NULL, `retrievedCount` INTEGER NOT NULL, `evidenceCoverage` REAL NOT NULL, `citationValidity` REAL NOT NULL, `retrievalLatencyMs` INTEGER NOT NULL, `providerLatencyMs` INTEGER NOT NULL, `totalLatencyMs` INTEGER NOT NULL, `inputTokens` INTEGER NOT NULL, `completionTokens` INTEGER NOT NULL, `failedRetrievals` INTEGER NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_executions_accountId` ON `assistant_executions` (`accountId`)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_executions_conversationId` ON `assistant_executions` (`conversationId`)")
            exec("CREATE TABLE IF NOT EXISTS `assistant_policies` (`accountId` TEXT NOT NULL, `allowRemoteProcessing` INTEGER NOT NULL, `providerId` TEXT NOT NULL, `retentionDays` INTEGER NOT NULL, `excludedDocumentIds` TEXT NOT NULL, `sensitiveCategories` TEXT NOT NULL, PRIMARY KEY(`accountId`))")
            exec("CREATE TABLE IF NOT EXISTS `assistant_embeddings` (`chunkId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `documentId` TEXT NOT NULL, `modelId` TEXT NOT NULL, `dimensions` INTEGER NOT NULL, `vectorJson` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`chunkId`, `modelId`))")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_embeddings_accountId` ON `assistant_embeddings` (`accountId`)")
            exec("CREATE INDEX IF NOT EXISTS `index_assistant_embeddings_documentId` ON `assistant_embeddings` (`documentId`)")
        }
    }

    /** adds account scoped automation records with dedupe constraints. */
    val MIGRATION_17_18: Migration = object : SqlMigration(17, 18) {
        override fun statements(exec: (String) -> Unit) {
            exec("CREATE TABLE IF NOT EXISTS `automation_records` (`accountId` TEXT NOT NULL, `kind` TEXT NOT NULL, `id` TEXT NOT NULL, `dedupeKey` TEXT NOT NULL, `status` TEXT NOT NULL, `dueAt` INTEGER, `processedAt` INTEGER, `nextAttemptAt` INTEGER, `attempts` INTEGER NOT NULL, `sortKey` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, PRIMARY KEY(`accountId`, `kind`, `id`))")
            exec("CREATE UNIQUE INDEX IF NOT EXISTS `index_automation_records_accountId_kind_dedupeKey` ON `automation_records` (`accountId`, `kind`, `dedupeKey`)")
            exec("CREATE INDEX IF NOT EXISTS `index_automation_records_accountId_kind_status` ON `automation_records` (`accountId`, `kind`, `status`)")
            exec("CREATE INDEX IF NOT EXISTS `index_automation_records_kind_processedAt_nextAttemptAt` ON `automation_records` (`kind`, `processedAt`, `nextAttemptAt`)")
        }
    }

    private const val SYNC_UUID =
        "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || " +
            "substr(hex(randomblob(2)),2) || '-' || substr('89ab',abs(random()) % 4 + 1,1) || " +
            "substr(hex(randomblob(2)),2) || '-' || hex(randomblob(6)))"

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
        MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
        MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18,
    )
}
