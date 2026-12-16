package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(tableName = "assistant_conversations", indices = [Index("accountId")])
data class AssistantConversationEntity(
    @androidx.room.PrimaryKey val id: String,
    val accountId: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val summary: String?,
    val contextClearedAt: Long?,
)

@Entity(
    tableName = "assistant_messages",
    foreignKeys = [ForeignKey(
        entity = AssistantConversationEntity::class,
        parentColumns = ["id"], childColumns = ["conversationId"], onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("conversationId"), Index("accountId"), Index(value = ["conversationId", "clientMessageId"])],
)
data class AssistantMessageEntity(
    @androidx.room.PrimaryKey val id: String,
    val conversationId: String,
    val accountId: String,
    val role: String,
    val text: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val clientMessageId: String?,
    val answerJson: String?,
)

@Entity(
    tableName = "assistant_citations",
    foreignKeys = [ForeignKey(
        entity = AssistantMessageEntity::class,
        parentColumns = ["id"], childColumns = ["messageId"], onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("messageId"), Index("accountId")],
)
data class AssistantCitationEntity(
    @androidx.room.PrimaryKey val id: String,
    val messageId: String,
    val accountId: String,
    val documentId: String,
    val documentVersion: Int,
    val pageNumber: Int?,
    val fieldId: String?,
    val evidenceId: String?,
    val snippet: String,
    val sourceType: String,
    val sourceVerified: Boolean,
    val documentTitle: String?,
)

@Entity(tableName = "assistant_feedback", primaryKeys = ["messageId", "accountId"])
data class AssistantFeedbackEntity(
    val messageId: String,
    val accountId: String,
    val rating: String,
    val createdAt: Long,
)

@Entity(tableName = "assistant_executions", indices = [Index("accountId"), Index("conversationId")])
data class AssistantExecutionEntity(
    @androidx.room.PrimaryKey val id: String,
    val accountId: String,
    val conversationId: String,
    val messageId: String,
    val intent: String,
    val providerId: String,
    val retrievedCount: Int,
    val evidenceCoverage: Double,
    val citationValidity: Double,
    val retrievalLatencyMs: Long,
    val providerLatencyMs: Long,
    val totalLatencyMs: Long,
    val promptTokens: Int,
    val completionTokens: Int,
    val failedRetrievals: Int,
    val status: String,
    val createdAt: Long,
)

@Entity(tableName = "assistant_policies")
data class AssistantPolicyEntity(
    @androidx.room.PrimaryKey val accountId: String,
    val allowRemoteProcessing: Boolean,
    val providerId: String,
    val retentionDays: Int,
    val excludedDocumentIds: String,
    val sensitiveCategories: String,
)

@Entity(tableName = "assistant_embeddings", primaryKeys = ["chunkId", "modelId"], indices = [Index("accountId"), Index("documentId")])
data class AssistantEmbeddingEntity(
    val chunkId: String,
    val accountId: String,
    val documentId: String,
    val modelId: String,
    val dimensions: Int,
    val vectorJson: String,
    val updatedAt: Long,
)
