package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AssistantDao {
    @Query("SELECT * FROM assistant_conversations WHERE accountId = :accountId ORDER BY updatedAt DESC")
    fun observeConversations(accountId: String): Flow<List<AssistantConversationEntity>>
    @Query("SELECT m.* FROM assistant_messages m INNER JOIN assistant_conversations c ON c.id = m.conversationId WHERE m.conversationId = :conversationId AND c.accountId = :accountId ORDER BY m.createdAt ASC")
    fun observeMessages(accountId: String, conversationId: String): Flow<List<AssistantMessageEntity>>
    @Query("SELECT * FROM assistant_conversations WHERE id = :id AND accountId = :accountId")
    suspend fun conversation(accountId: String, id: String): AssistantConversationEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(entity: AssistantConversationEntity)
    @Query("UPDATE assistant_conversations SET title = :title, updatedAt = :at WHERE id = :id AND accountId = :accountId")
    suspend fun rename(accountId: String, id: String, title: String, at: Long): Int
    @Query("UPDATE assistant_conversations SET contextClearedAt = :at WHERE id = :id AND accountId = :accountId")
    suspend fun clearContext(accountId: String, id: String, at: Long): Int
    @Query("DELETE FROM assistant_conversations WHERE id = :id AND accountId = :accountId")
    suspend fun deleteConversation(accountId: String, id: String): Int
    @Query("UPDATE assistant_conversations SET updatedAt = MAX(updatedAt, :at) WHERE id = :id")
    suspend fun touch(id: String, at: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMessage(entity: AssistantMessageEntity)
    @Query("UPDATE assistant_messages SET status = :status, updatedAt = :at WHERE id = :id")
    suspend fun markStatus(id: String, status: String, at: Long): Int
    @Query("SELECT * FROM assistant_messages WHERE id = :id")
    suspend fun message(id: String): AssistantMessageEntity?
    @Query("SELECT * FROM assistant_messages WHERE conversationId = :conversationId AND clientMessageId = :clientMessageId AND role = 'ASSISTANT' LIMIT 1")
    suspend fun assistantByClientId(conversationId: String, clientMessageId: String): AssistantMessageEntity?
    @Query("DELETE FROM assistant_messages WHERE id = :id")
    suspend fun deleteMessage(id: String)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCitations(citations: List<AssistantCitationEntity>)
    @Query("DELETE FROM assistant_citations WHERE messageId = :messageId")
    suspend fun deleteCitations(messageId: String)
    @Query("SELECT * FROM assistant_citations WHERE messageId = :messageId")
    suspend fun citations(messageId: String): List<AssistantCitationEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExecution(entity: AssistantExecutionEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFeedback(entity: AssistantFeedbackEntity)
    @Query("SELECT * FROM assistant_policies WHERE accountId = :accountId")
    suspend fun policy(accountId: String): AssistantPolicyEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePolicy(entity: AssistantPolicyEntity)
    @Query("SELECT id FROM assistant_conversations WHERE accountId = :accountId AND updatedAt < :cutoff")
    suspend fun expiredConversations(accountId: String, cutoff: Long): List<String>
    @Query("DELETE FROM assistant_conversations WHERE accountId = :accountId AND updatedAt < :cutoff")
    suspend fun deleteExpiredConversations(accountId: String, cutoff: Long): Int
}
