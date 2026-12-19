package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.automation.AutomationFactProvider
import com.keepsake.domain.automation.AutomationStore
import com.keepsake.domain.graph.GraphEditor
import com.keepsake.domain.graph.GraphRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.TagRepository
import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.timeline.ReminderPolicyRepository
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.SystemTimelineClock
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineEventEditor
import com.keepsake.domain.timeline.TimelineRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .setDriver(BundledSQLiteDriver())
            .addCallback(SearchIndexSchema.callback)
            .addMigrations(*KeepsakeMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun provideAutomationDao(db: AppDatabase): AutomationDao = db.automationDao()

    @Provides
    @Singleton
    fun provideAutomationStore(dao: AutomationDao): AutomationStore = RoomAutomationStore(dao)

    @Provides
    @Singleton
    fun provideAutomationFactProvider(dao: AutomationDao): AutomationFactProvider = RoomAutomationFactProvider(dao)

    @Provides
    @Singleton
    fun provideDocumentDao(db: AppDatabase): DocumentDao =
        db.documentDao()

    @Provides
    @Singleton
    fun provideDocumentRepository(db: AppDatabase, recorder: SyncChangeRecorder): DocumentRepository =
        LocalDocumentRepository(db, db.documentDao(), recorder)

    @Provides
    @Singleton
    fun provideChunkDao(db: AppDatabase): ChunkDao = db.chunkDao()

    @Provides
    @Singleton
    fun provideExtractedFieldDao(db: AppDatabase): ExtractedFieldDao = db.extractedFieldDao()

    @Provides
    @Singleton
    fun provideEventDao(db: AppDatabase): EventDao = db.eventDao()

    @Provides
    @Singleton
    fun provideTimelineClock(): TimelineClock = SystemTimelineClock()

    @Provides
    @Singleton
    fun provideTimelineEventDao(db: AppDatabase): TimelineEventDao = db.timelineEventDao()

    @Provides
    @Singleton
    fun provideReminderDao(db: AppDatabase): ReminderDao = db.reminderDao()

    @Provides
    @Singleton
    fun provideTimelineRepository(db: AppDatabase): TimelineRepository =
        RoomTimelineRepository(db.timelineEventDao(), SystemTimelineClock())

    @Provides
    @Singleton
    fun provideTimelineEventEditor(db: AppDatabase): TimelineEventEditor =
        RoomTimelineEventEditor(db, db.timelineEventDao())

    @Provides
    @Singleton
    fun provideReminderRepository(db: AppDatabase): ReminderRepository =
        RoomReminderRepository(db.reminderDao())

    @Provides
    @Singleton
    fun provideReminderPolicyRepository(db: AppDatabase): ReminderPolicyRepository =
        RoomReminderPolicyRepository(db.reminderDao())


    @Provides
    @Singleton
    fun provideGraphRepository(db: AppDatabase): GraphRepository = RoomGraphRepository(
        relationships = db.graphRelationshipDao(),
        entities = db.entityDao(),
        documents = db.documentDao(),
        events = db.eventDao(),
        aliases = db.entityAliasDao(),
        merges = db.entityMergeDao(),
        links = db.documentEntityDao(),
    )

    @Provides
    @Singleton
    fun provideGraphEditor(db: AppDatabase, reader: GraphRepository): GraphEditor =
        RoomGraphEditor(
            db = db,
            reader = reader,
            relationships = db.graphRelationshipDao(),
            audit = db.graphAuditDao(),
            entities = db.entityDao(),
            aliases = db.entityAliasDao(),
            merges = db.entityMergeDao(),
            links = db.documentEntityDao(),
        )

    @Provides
    @Singleton
    fun provideTagRepository(db: AppDatabase): TagRepository =
        RoomTagRepository(db, db.tagDao())

    @Provides
    @Singleton
    fun provideProcessingJobDao(db: AppDatabase): ProcessingJobDao =
        db.processingJobDao()

    @Provides
    @Singleton
    fun provideProcessingJobRepository(dao: ProcessingJobDao): ProcessingJobRepository =
        RoomProcessingJobRepository(dao)

    @Provides
    @Singleton
    fun provideExtractionRepository(db: AppDatabase): ExtractionRepository =
        RoomExtractionRepository(db, db.extractedPageDao(), db.chunkDao())

    @Provides
    @Singleton
    fun provideSyncOperationDao(db: AppDatabase): SyncOperationDao =
        db.syncOperationDao()

    @Provides
    @Singleton
    fun provideSyncOutboxRepository(dao: SyncOperationDao): SyncOutboxRepository =
        RoomSyncOutboxRepository(dao)
}
