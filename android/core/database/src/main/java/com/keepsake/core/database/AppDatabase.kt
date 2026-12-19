package com.keepsake.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@TypeConverters(KeepsakeConverters::class)
@Database(
    entities = [
        DocumentEntity::class,
        DocumentVersionEntity::class,
        TextChunkEntity::class,
        ExtractedPageEntity::class,
        DocumentAnalysisEntity::class,
        ExtractedFieldEntity::class,
        ExtractionRunEntity::class,
        EntityRecord::class,
        DocumentEntityRelation::class,
        EventEntity::class,
        RelationshipEntity::class,
        TagEntity::class,
        DocumentTagCrossRef::class,
        ProcessingJobEntity::class,
        SyncOperationEntity::class,
        SearchHistoryEntity::class,
        EventDocumentEntity::class,
        ReminderEntity::class,
        ReminderPolicyEntity::class,
        EntityAliasEntity::class,
        EntityMergeEntity::class,
        GraphAuditEntity::class,
        SyncStateEntity::class,
        SyncConflictEntity::class,
        DeviceRegistrationEntity::class,
        LocalTransferEntity::class,
        TransferPartEntity::class,
        ReconciliationFindingEntity::class,
        AssistantConversationEntity::class, AssistantMessageEntity::class, AssistantCitationEntity::class,
        AssistantFeedbackEntity::class, AssistantExecutionEntity::class, AssistantPolicyEntity::class,
        AssistantEmbeddingEntity::class,
        AutomationRecordEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun documentVersionDao(): DocumentVersionDao
    abstract fun entityDao(): EntityDao
    abstract fun documentEntityDao(): DocumentEntityDao
    abstract fun eventDao(): EventDao
    abstract fun graphRelationshipDao(): GraphRelationshipDao

    abstract fun entityAliasDao(): EntityAliasDao

    abstract fun entityMergeDao(): EntityMergeDao

    abstract fun graphAuditDao(): GraphAuditDao
    abstract fun tagDao(): TagDao
    abstract fun processingJobDao(): ProcessingJobDao
    abstract fun syncOperationDao(): SyncOperationDao
    abstract fun documentAnalysisDao(): DocumentAnalysisDao
    abstract fun extractionRunDao(): ExtractionRunDao
    abstract fun extractedFieldDao(): ExtractedFieldDao
    abstract fun reconciliationFindingDao(): ReconciliationFindingDao
    abstract fun chunkDao(): ChunkDao
    abstract fun extractedPageDao(): ExtractedPageDao
    abstract fun transactionDao(): TransactionDao
    abstract fun searchIndexDao(): SearchIndexDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun timelineEventDao(): TimelineEventDao
    abstract fun reminderDao(): ReminderDao
    abstract fun syncStateDao(): SyncStateDao
    abstract fun syncConflictDao(): SyncConflictDao
    abstract fun deviceRegistrationDao(): DeviceRegistrationDao

    abstract fun localTransferDao(): LocalTransferDao
    abstract fun assistantDao(): AssistantDao
    abstract fun assistantRetrievalDao(): AssistantRetrievalDao
    abstract fun assistantGraphDao(): AssistantGraphDao
    abstract fun automationDao(): AutomationDao

    companion object {
        const val NAME = "keepsake.db"

        /** Schema version written by this build. */
        const val VERSION = 18
    }
}
