package com.keepsake.domain

import com.keepsake.core.model.Answer
import com.keepsake.core.model.Entity
import com.keepsake.core.model.Relation

interface SearchRepository {
    suspend fun fullText(query: String, limit: Int): List<com.keepsake.core.model.Chunk>
    suspend fun semantic(query: String, limit: Int): List<com.keepsake.core.model.Chunk>
}

interface AnswerRepository {
    suspend fun grounded(question: String, limit: Int): Answer
}

interface GraphRepository {
    suspend fun related(documentId: String): List<Entity>
    suspend fun relatedFrom(entityId: String): List<Relation>
}

interface SyncRepository {
    suspend fun isEnabled(): Boolean
    suspend fun enable()
    suspend fun disable()
}
