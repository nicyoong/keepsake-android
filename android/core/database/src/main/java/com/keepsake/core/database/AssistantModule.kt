package com.keepsake.core.database
import com.keepsake.domain.assistant.AssistantAccountProvider
import com.keepsake.domain.automation.AutomationAccountProvider
import com.keepsake.domain.assistant.AssistantOrchestrator
import com.keepsake.domain.assistant.AssistantPolicyRepository
import com.keepsake.domain.assistant.AssistantRepository
import com.keepsake.domain.assistant.AssistantRetrievalRepository
import com.keepsake.domain.assistant.AssistantRunner
import com.keepsake.domain.assistant.ConversationManager
import com.keepsake.domain.assistant.HashingEmbeddingProvider
import com.keepsake.domain.assistant.HybridRetriever
import com.keepsake.domain.assistant.PolicyGuard
import com.keepsake.domain.search.SearchRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
/** Wires the device assistant over existing Room data, search and embeddings. */
@Module
@InstallIn(SingletonComponent::class)
object AssistantModule {
    @Provides
    @Singleton
    fun provideAssistantAccountScope(db: AppDatabase): AssistantAccountScope = AssistantAccountScope(db.syncStateDao())
    @Provides
    @Singleton
    fun provideAssistantAccountProvider(scope: AssistantAccountScope): AssistantAccountProvider = scope
    @Provides
    @Singleton
    fun provideAutomationAccountProvider(scope: AssistantAccountScope): AutomationAccountProvider = scope
    @Provides
    @Singleton
    fun provideAssistantRetrievalRepository(
        db: AppDatabase,
        search: SearchRepository,
        scope: AssistantAccountScope,
    ): AssistantRetrievalRepository = RoomAssistantRetrievalRepository(
        AssistantStructuredSource(db.assistantRetrievalDao(), scope),
        AssistantTextSource(search, db.assistantRetrievalDao(), HashingEmbeddingProvider(), scope),
        AssistantGraphSource(db.assistantGraphDao(), scope),
    )
    @Provides
    @Singleton
    fun provideHybridRetriever(repository: AssistantRetrievalRepository): HybridRetriever =
        HybridRetriever(repository)
    @Provides
    @Singleton
    fun provideRoomAssistantRepository(db: AppDatabase): RoomAssistantRepository =
        RoomAssistantRepository(db.assistantDao())
    @Provides
    @Singleton
    fun provideAssistantRepository(repository: RoomAssistantRepository): AssistantRepository = repository
    @Provides
    @Singleton
    fun provideAssistantPolicyRepository(repository: RoomAssistantRepository): AssistantPolicyRepository = repository
    @Provides
    @Singleton
    fun provideConversationManager(repository: AssistantRepository): ConversationManager =
        ConversationManager(repository)
    @Provides
    @Singleton
    fun providePolicyGuard(repository: AssistantPolicyRepository): PolicyGuard = PolicyGuard(repository)
    @Provides
    @Singleton
    fun provideAssistantEmbeddingIndexer(db: AppDatabase): AssistantEmbeddingIndexer =
        AssistantEmbeddingIndexer(db)
    @Provides
    @Singleton
    fun provideAssistantRunner(
        conversations: ConversationManager,
        repository: AssistantRepository,
        retriever: HybridRetriever,
        policies: PolicyGuard,
    ): AssistantRunner = AssistantOrchestrator(conversations, repository, retriever, policies = policies)
}
